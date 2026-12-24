package com.example.fernhill.rag;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingSearchRequest;
import dev.langchain4j.store.embedding.EmbeddingStore;
import java.util.List;
import org.springframework.stereotype.Service;

import static com.example.fernhill.rag.KnowledgeIngestor.AUDIENCE;
import static dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey;

/** Plain semantic search, without a chat model. */
@Service
class KnowledgeSearch {

    record Hit(String file, double score, String text) {}

    private final EmbeddingModel embeddingModel;
    private final EmbeddingStore<TextSegment> store;

    KnowledgeSearch(EmbeddingModel embeddingModel, EmbeddingStore<TextSegment> store) {
        this.embeddingModel = embeddingModel;
        this.store = store;
    }

    List<Hit> search(String query, int maxResults) {
        EmbeddingSearchRequest request = EmbeddingSearchRequest.builder()
                .query(query) // used by stores that also search by keyword
                .queryEmbedding(embeddingModel.embed(query).content())
                .filter(metadataKey(AUDIENCE).isEqualTo("customer"))
                .maxResults(maxResults)
                .build();
        return store.search(request).matches().stream()
                .map(match -> new Hit(match.embedded().metadata().getString(Document.FILE_NAME),
                        match.score(), match.embedded().text()))
                .toList();
    }
}
