package com.example.fernhill.chat;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.chat.request.ChatRequest;
import dev.langchain4j.model.chat.request.ResponseFormat;
import dev.langchain4j.model.chat.request.ResponseFormatType;
import dev.langchain4j.model.chat.request.json.JsonObjectSchema;
import dev.langchain4j.model.chat.request.json.JsonSchema;
import java.util.List;
import org.springframework.stereotype.Service;
import tools.jackson.databind.json.JsonMapper;

@Service
class BookingRequestExtractor {

    record BookingRequest(String customer, String bike, String service) {}

    private static final ResponseFormat FORMAT = ResponseFormat.builder()
            .type(ResponseFormatType.JSON)
            .jsonSchema(JsonSchema.builder()
                    .name("BookingRequest")
                    .rootElement(JsonObjectSchema.builder()
                            .addStringProperty("customer", "name of the customer")
                            .addStringProperty("bike", "make and model of the bike")
                            .addEnumProperty("service", List.of("BASIC", "FULL", "REPAIR"))
                            .required("customer", "bike", "service")
                            .build())
                    .build())
            .build();

    private final ChatModel chatModel;
    private final JsonMapper json;

    BookingRequestExtractor(ChatModel chatModel, JsonMapper json) {
        this.chatModel = chatModel;
        this.json = json;
    }

    BookingRequest extract(String email) {
        String answer = chatModel.chat(ChatRequest.builder()
                        .messages(UserMessage.from("Extract the workshop booking from this email:\n" + email))
                        .responseFormat(FORMAT)
                        .build())
                .aiMessage().text();
        return json.readValue(answer, BookingRequest.class);
    }
}
