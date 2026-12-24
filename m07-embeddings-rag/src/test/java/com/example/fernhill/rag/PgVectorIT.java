package com.example.fernhill.rag;

import com.example.fernhill.rag.KnowledgeSearch.Hit;
import dev.langchain4j.store.embedding.EmbeddingStore;
import dev.langchain4j.store.embedding.pgvector.PgVectorEmbeddingStore;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.DefaultApplicationArguments;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.context.ActiveProfiles;

import static org.assertj.core.api.Assertions.assertThat;

/** Needs PostgreSQL with pgvector: docker compose up -d, then set PGVECTOR_URL. */
@SpringBootTest(properties = "OPENAI_API_KEY=test-key")
@ActiveProfiles("pgvector")
@EnabledIfEnvironmentVariable(named = "PGVECTOR_URL", matches = "jdbc:postgresql:.+")
class PgVectorIT {

    @Autowired EmbeddingStore<?> store;
    @Autowired KnowledgeSearch search;
    @Autowired KnowledgeIngestor ingestor;
    @Autowired JdbcClient jdbc;

    @Test
    void searches_by_meaning_and_keyword_in_postgres() {
        assertThat(store).isInstanceOf(PgVectorEmbeddingStore.class);

        List<Hit> hits = search.search("hygiene seal", 3);

        assertThat(hits.getFirst().file()).isEqualTo("returns.txt");
    }

    @Test
    void ingesting_again_keeps_the_row_count() {
        long before = rows();

        ingestor.run(new DefaultApplicationArguments());

        assertThat(rows()).isEqualTo(before);
    }

    private long rows() {
        return jdbc.sql("SELECT count(*) FROM knowledge").query(Long.class).single();
    }
}
