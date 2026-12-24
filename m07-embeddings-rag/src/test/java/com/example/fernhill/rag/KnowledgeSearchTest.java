package com.example.fernhill.rag;

import com.example.fernhill.rag.KnowledgeSearch.Hit;
import dev.langchain4j.data.document.Document;
import dev.langchain4j.data.segment.TextSegment;
import dev.langchain4j.store.embedding.EmbeddingStore;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;

import static org.assertj.core.api.Assertions.assertThat;

@SpringBootTest(properties = "OPENAI_API_KEY=test-key")
class KnowledgeSearchTest {

    @Autowired KnowledgeSearch search;
    @Autowired KnowledgeIngestor ingestor;
    @Autowired EmbeddingStore<TextSegment> store;

    @Test
    void finds_the_text_by_meaning() {
        List<Hit> hits = search.search("My frame cracked, will you pay for it?", 3);

        assertThat(hits.getFirst().file()).isEqualTo("warranty.txt");
        assertThat(hits).isSortedAccordingTo((a, b) -> Double.compare(b.score(), a.score()));
    }

    @Test
    void never_returns_staff_documents() {
        assertThat(search.search("goodwill repair after the warranty has ended", 20))
                .isNotEmpty()
                .noneMatch(hit -> hit.file().equals("goodwill.txt"));
    }

    @Test
    void ingesting_twice_does_not_duplicate() {
        int before = search.search("service", 100).size();

        ingestor.run(new DefaultApplicationArguments());

        assertThat(search.search("service", 100)).hasSize(before);
    }

    @Test
    void replaces_a_changed_document() {
        Document changed = Document.from("Bikes can be returned within 21 days.");
        changed.metadata().put(Document.FILE_NAME, "returns.txt");

        ingestor.replace(changed, "customer");

        assertThat(search.search("How long can I return a bike?", 100))
                .filteredOn(hit -> hit.file().equals("returns.txt"))
                .singleElement().extracting(Hit::text).asString().contains("21 days");
    }
}
