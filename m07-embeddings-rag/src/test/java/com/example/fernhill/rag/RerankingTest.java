package com.example.fernhill.rag;

import dev.langchain4j.data.message.UserMessage;
import dev.langchain4j.rag.AugmentationRequest;
import dev.langchain4j.rag.AugmentationResult;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.content.Content;
import dev.langchain4j.rag.content.aggregator.ReRankingContentAggregator;
import dev.langchain4j.rag.query.Metadata;
import dev.langchain4j.test.mock.MockScoringModel;
import java.util.List;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class RerankingTest {

    @Test
    void keeps_only_what_the_scoring_model_finds_relevant() {
        DefaultRetrievalAugmentor augmentor = DefaultRetrievalAugmentor.builder()
                .contentRetriever(query -> List.of(
                        Content.from("Our shop opens at nine."),
                        Content.from("Tyres are not covered by the warranty."),
                        Content.from("Frames are covered for five years.")))
                .contentAggregator(ReRankingContentAggregator.builder()
                        .scoringModel(MockScoringModel.thatScores(
                                text -> text.contains("Frames") ? 0.9 : text.contains("warranty") ? 0.6 : 0.1))
                        .minScore(0.5)
                        .maxResults(2)
                        .build())
                .build();

        UserMessage question = UserMessage.from("How long is my frame covered?");
        AugmentationResult result = augmentor.augment(
                new AugmentationRequest(question, Metadata.from(question, "c1", List.of())));

        assertThat(result.contents()).extracting(content -> content.textSegment().text())
                .containsExactly("Frames are covered for five years.", "Tyres are not covered by the warranty.");
    }
}
