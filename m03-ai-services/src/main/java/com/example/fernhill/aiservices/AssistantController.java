package com.example.fernhill.aiservices;

import com.example.fernhill.aiservices.QuestionClassifier.Topic;
import dev.langchain4j.model.output.TokenUsage;
import dev.langchain4j.service.Result;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

@RestController
class AssistantController {

    record Question(String text) {}

    record Answer(Topic topic, String text, Integer tokens) {}

    private final QuestionClassifier classifier;
    private final ShopAssistant assistant;

    AssistantController(QuestionClassifier classifier, ShopAssistant assistant) {
        this.classifier = classifier;
        this.assistant = assistant;
    }

    @PostMapping("/questions")
    Answer ask(@RequestBody Question question) {
        Topic topic = classifier.classify(question.text());
        if (topic == Topic.OTHER) {
            return new Answer(topic, "I can only help with bikes and the workshop.", 0);
        }
        Result<String> result = assistant.answer("Fernhill Cycles", 3, question.text());
        TokenUsage usage = result.tokenUsage(); // null when the provider reports no usage
        return new Answer(topic, result.content(), usage == null ? null : usage.totalTokenCount());
    }
}
