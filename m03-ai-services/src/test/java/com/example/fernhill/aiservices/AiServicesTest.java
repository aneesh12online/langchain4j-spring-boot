package com.example.fernhill.aiservices;

import com.example.fernhill.aiservices.QuestionClassifier.Topic;
import dev.langchain4j.data.message.AiMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.test.mock.MockChatModel;
import dev.langchain4j.test.service.AiServiceCapture;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.assertj.MockMvcTester;

import static dev.langchain4j.test.LangChain4jAssertions.assertThat;
import static dev.langchain4j.test.service.AiServiceCapture.capture;

@SpringBootTest(properties = "OPENAI_API_KEY=test-key")
@AutoConfigureMockMvc
class AiServicesTest {

    @TestBean(name = "openAiChatModel")
    ChatModel openAiChatModel;

    @TestBean(name = "fastChatModel")
    ChatModel fastChatModel;

    static ChatModel openAiChatModel() {
        return MockChatModel.thatResponds("Yes, we service all makes.").thenRepeats();
    }

    static ChatModel fastChatModel() {
        return MockChatModel.thatResponds(request -> {
            String text = request.messages().getLast().toString();
            return AiMessage.from(text.contains("pizza") ? "OTHER" : "WORKSHOP");
        }).thenRepeats();
    }

    @Autowired ShopAssistant assistant;
    @Autowired QuestionClassifier classifier;
    @Autowired AiServiceInventory inventory;
    @Autowired MockMvcTester mvc;

    @Test
    void fills_the_system_prompt_from_the_resource_file() {
        AiServiceCapture capture = capture(() -> assistant.answer("Fernhill Cycles", 2, "Do you service e-bikes?"));

        assertThat(capture.lastRequest())
                .hasSystemMessageContaining("shop assistant of Fernhill Cycles")
                .hasSystemMessageContaining("at most 2 sentences")
                .hasLastUserMessageContaining("Do you service e-bikes?");
    }

    @Test
    void uses_parameter_names_as_template_variables() {
        AiServiceCapture capture = capture(() -> assistant.translate("The brakes squeak", "German"));

        assertThat(capture.lastRequest())
                .hasLastUserMessageContaining("Translate into German:\nThe brakes squeak");
    }

    @Test
    void returns_an_enum() {
        assertThat(classifier.classify("My gears slip")).isEqualTo(Topic.WORKSHOP);
    }

    @Test
    void answers_over_http() {
        assertThat(post("Can you fix my gears?")).hasStatusOk().bodyJson()
                .isLenientlyEqualTo("{\"topic\":\"WORKSHOP\",\"text\":\"Yes, we service all makes.\"}");
    }

    @Test
    void does_not_call_the_large_model_for_other_topics() {
        AiServiceCapture capture = capture(() -> post("Order me a pizza").exchange());

        assertThat(capture.invocations()).hasSize(1);
    }

    @Test
    void both_services_are_registered() {
        assertThat(inventory.names()).containsExactlyInAnyOrder("ShopAssistant", "QuestionClassifier");
    }

    private MockMvcTester.MockMvcRequestBuilder post(String text) {
        return mvc.post().uri("/questions").contentType(MediaType.APPLICATION_JSON)
                .content("{\"text\":\"" + text + "\"}");
    }
}
