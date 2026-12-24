package com.example.fernhill.rag;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.chat.ChatModel;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.rag.DefaultRetrievalAugmentor;
import dev.langchain4j.rag.RetrievalAugmentor;
import dev.langchain4j.rag.content.injector.DefaultContentInjector;
import dev.langchain4j.rag.content.retriever.ContentRetriever;
import dev.langchain4j.rag.content.retriever.EmbeddingStoreContentRetriever;
import dev.langchain4j.rag.query.Query;
import dev.langchain4j.rag.query.transformer.CompressingQueryTransformer;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.filter.Filter;
import java.util.List;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import static com.example.fernhill.rag.KnowledgeIngestor.AUDIENCE;
import static dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey;

@Configuration
class RetrievalConfig {

    @Bean
    ContentRetriever knowledgeRetriever(EmbeddingModel embeddingModel, EmbeddingStore<TextSegment> store,
                                        @Value("${fernhill.rag.min-score:0.0}") double minScore) {
        return EmbeddingStoreContentRetriever.builder()
                .embeddingModel(embeddingModel)
                .embeddingStore(store)
                .maxResults(4)
                .minScore(minScore)
                .dynamicFilter(RetrievalConfig::visibleTo)
                .build();
    }

    @Bean
    RetrievalAugmentor retrievalAugmentor(ContentRetriever knowledgeRetriever, ChatModel chatModel) {
        return DefaultRetrievalAugmentor.builder()
                .queryTransformer(CompressingQueryTransformer.builder().chatModel(chatModel).build())
                .contentRetriever(knowledgeRetriever)
                .contentInjector(DefaultContentInjector.builder()
                        .metadataKeysToInclude(List.of(Document.FILE_NAME))
                        .build())
                .build();
    }

    /** Staff see everything. Everybody else, also when the role is missing, sees customer documents only. */
    private static Filter visibleTo(Query query) {
        String role = query.metadata().invocationParameters().getOrDefault("role", "customer");
        return "staff".equals(role)
                ? metadataKey(AUDIENCE).isIn("customer", "staff")
                : metadataKey(AUDIENCE).isEqualTo("customer");
    }
}
