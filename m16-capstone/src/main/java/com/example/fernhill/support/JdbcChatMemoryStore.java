package com.example.fernhill.support;

import dev.langchain4j.data.message.ChatMessage;
import dev.langchain4j.store.memory.chat.ChatMemoryStore;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.List;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Repository;

import static dev.langchain4j.data.message.ChatMessageDeserializer.messagesFromJson;
import static dev.langchain4j.data.message.ChatMessageSerializer.messagesToJson;

@Repository
class JdbcChatMemoryStore implements ChatMemoryStore {

    private final JdbcClient jdbc;

    JdbcChatMemoryStore(JdbcClient jdbc) {
        this.jdbc = jdbc;
    }

    @Override
    public List<ChatMessage> getMessages(Object memoryId) {
        return jdbc.sql("select messages from chat_memory where memory_id = ?")
                .param(memoryId.toString())
                .query(String.class)
                .optional()
                .map(json -> messagesFromJson(json))
                .orElse(List.of());
    }

    @Override
    public void updateMessages(Object memoryId, List<ChatMessage> messages) {
        String json = messagesToJson(messages);
        Timestamp now = Timestamp.from(Instant.now());
        int updated = jdbc.sql("update chat_memory set messages = ?, updated_at = ? where memory_id = ?")
                .params(json, now, memoryId.toString())
                .update();
        if (updated == 0) {
            jdbc.sql("insert into chat_memory (messages, updated_at, memory_id) values (?, ?, ?)")
                    .params(json, now, memoryId.toString())
                    .update();
        }
    }

    @Override
    public void deleteMessages(Object memoryId) {
        jdbc.sql("delete from chat_memory where memory_id = ?").param(memoryId.toString()).update();
    }

    int deleteOlderThan(Instant cutoff) {
        return jdbc.sql("delete from chat_memory where updated_at < ?").param(Timestamp.from(cutoff)).update();
    }
}
