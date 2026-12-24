package com.example.fernhill.rag;

import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.document.loader.ClassPathDocumentLoader;
import dev.langchain4j.data.document.splitter.DocumentSplitters;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.model.embedding.EmbeddingModel;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.EmbeddingStoreIngestor;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

import static dev.langchain4j.data.document.Document.FILE_NAME;
import static dev.langchain4j.store.embedding.filter.MetadataFilterBuilder.metadataKey;

@Component
class KnowledgeIngestor implements ApplicationRunner {

    static final String AUDIENCE = "audience";

    private static final Logger log = LoggerFactory.getLogger(KnowledgeIngestor.class);

    private final EmbeddingStore<TextSegment> store;
    private final EmbeddingStoreIngestor ingestor;

    KnowledgeIngestor(EmbeddingModel embeddingModel, EmbeddingStore<TextSegment> store) {
        this.store = store;
        this.ingestor = EmbeddingStoreIngestor.builder()
                .documentSplitter(DocumentSplitters.recursive(400, 60))
                // the file name is part of what gets embedded, so a chunk keeps its topic
                .textSegmentTransformer(segment -> TextSegment.from(
                        segment.metadata().getString(FILE_NAME) + "\n" + segment.text(), segment.metadata()))
                .embeddingModel(embeddingModel)
                .embeddingStore(store)
                .build();
    }

    @Override
    public void run(ApplicationArguments args) {
        for (String audience : List.of("customer", "staff")) {
            ClassPathDocumentLoader.loadDocuments("knowledge/" + audience)
                    .forEach(document -> replace(document, audience));
        }
    }

    /** Removes the old chunks of the file first, so running it twice does not store it twice. */
    void replace(Document document, String audience) {
        String file = document.metadata().getString(FILE_NAME);
        document.metadata().put(AUDIENCE, audience);
        store.removeAll(metadataKey(FILE_NAME).isEqualTo(file));
        ingestor.ingest(document);
        log.info("Ingested {} for {}", file, audience);
    }
}
