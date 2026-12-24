package com.example.fernhill.testing;

import dev.langchain4j.exception.InternalServerException;
import dev.langchain4j.service.AiServices;
import dev.langchain4j.service.tool.ToolExecutionErrorHandler;
import dev.langchain4j.test.mock.MockChatModel;
import dev.langchain4j.test.service.AiServiceCapture;
import java.util.Map;
import org.junit.jupiter.api.Test;

import static dev.langchain4j.test.LangChain4jAssertions.assertThat;
import static dev.langchain4j.test.service.AiServiceCapture.capture;
import static dev.langchain4j.test.service.AiServiceCapture.captureExpectingFailure;

class WorkshopAssistantTest {

    @Test
    void looks_up_the_booking_before_answering() {
        MockChatModel model = MockChatModel
                .thatCallsTool("bookingStatus", Map.of("bookingNumber", "FC-102"))
                .thenResponds("Your bike is ready.");

        AiServiceCapture capture = capture(() -> assistant(model).chat("Is FC-102 done?"));

        assertThat(capture)
                .hasToolExecutedWith("bookingStatus", Map.of("bookingNumber", "FC-102"))
                .hasNoFailedToolExecutions()
                .hasOwnChatModelCallCount(2);
        assertThat(capture.lastRequest().messages().getLast().toString()).contains("ready for collection");
    }

    @Test
    void an_unknown_booking_is_reported_to_the_model_not_thrown() {
        MockChatModel model = MockChatModel
                .thatCallsTool("bookingStatus", Map.of("bookingNumber", "FC-999"))
                .thenResponds("I cannot find booking FC-999.");

        AiServiceCapture capture = capture(() -> assistant(model).chat("Is FC-999 done?"));

        assertThat(capture).hasSucceeded().hasToolExecutionFailed("bookingStatus");
    }

    @Test
    void provider_errors_reach_the_caller() {
        MockChatModel model = MockChatModel.thatFails(new InternalServerException("down"));

        AiServiceCapture capture = captureExpectingFailure(() -> assistant(model).chat("Hello"));

        assertThat(capture).hasFailedWith(InternalServerException.class);
    }

    static WorkshopAssistant assistant(MockChatModel model) {
        return AiServices.builder(WorkshopAssistant.class)
                .chatModel(model)
                .tools(new BookingTools())
                .toolExecutionErrorHandler(ToolExecutionErrorHandler.failInvocationUnlessVisibleToLlm())
                .build();
    }
}
