package com.example.fernhill.supervisor;

import dev.langchain4j.agentic.scope.AgenticScopeKey;
import dev.langchain4j.agentic.scope.AgenticScopeSerializer;
import dev.langchain4j.agentic.scope.AgenticScopeStore;
import dev.langchain4j.agentic.scope.DefaultAgenticScope;
import java.util.HashSet;
import java.util.Optional;
import java.util.Set;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;

/** Keeps the state of a workflow after every step, so that it survives a restart. */
@Component
class JdbcAgenticScopeStore implements AgenticScopeStore {

    private final JdbcClient jdbc;

    JdbcAgenticScopeStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public boolean save(AgenticScopeKey key, DefaultAgenticScope scope) {
        String state = AgenticScopeSerializer.toJson(scope);
        int updated = jdbc.sql("UPDATE agentic_scope SET state = ? WHERE agent_id = ? AND memory_id = ?")
                .params(state, key.agentId(), key.memoryId().toString()).update();
        if (updated == 0) {
            jdbc.sql("INSERT INTO agentic_scope (agent_id, memory_id, state) VALUES (?, ?, ?)")
                    .params(key.agentId(), key.memoryId().toString(), state).update();
        }
        return true;
    }

    @Override
    public Optional<DefaultAgenticScope> load(AgenticScopeKey key) {
        return jdbc.sql("SELECT state FROM agentic_scope WHERE agent_id = ? AND memory_id = ?")
                .params(key.agentId(), key.memoryId().toString())
                .query(String.class).optional()
                .map(AgenticScopeSerializer::fromJson);
    }

    @Override
    public boolean delete(AgenticScopeKey key) {
        return jdbc.sql("DELETE FROM agentic_scope WHERE agent_id = ? AND memory_id = ?")
                .params(key.agentId(), key.memoryId().toString()).update() > 0;
    }

    @Override
    public Set<AgenticScopeKey> getAllKeys() {
        return new HashSet<>(jdbc.sql("SELECT agent_id, memory_id FROM agentic_scope")
                .query((row, n) -> new AgenticScopeKey(row.getString(1), row.getString(2))).list());
    }
}
