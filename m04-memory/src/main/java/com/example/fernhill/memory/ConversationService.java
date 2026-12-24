package com.example.fernhill.memory;

import dev.langchain4j.memory.ChatMemory;
import java.time.Duration;
import java.time.Instant;
import java.util.concurrent.locks.Lock;
import java.util.concurrent.locks.ReentrantLock;
import org.springframework.stereotype.Service;

/** Keeps one conversation from being used by two requests at once, and cleans up old ones. */
@Service
class ConversationService {

    private static final int STRIPES = 64;

    private final ShopAssistant assistant;
    private final JdbcChatMemoryStore store;
    private final Lock[] locks = new Lock[STRIPES];

    ConversationService(ShopAssistant assistant, JdbcChatMemoryStore store) {
        this.assistant = assistant;
        this.store = store;
        for (int i = 0; i < STRIPES; i++) {
            locks[i] = new ReentrantLock();
        }
    }

    String chat(String conversationId, String message) {
        Lock lock = locks[Math.floorMod(conversationId.hashCode(), STRIPES)];
        lock.lock();
        try {
            return assistant.chat(conversationId, message);
        } finally {
            lock.unlock();
        }
    }

    void forget(String conversationId) {
        ChatMemory memory = assistant.getChatMemory(conversationId);
        if (memory != null) {
            memory.clear();
            assistant.evictChatMemory(conversationId);
        }
        store.deleteMessages(conversationId);
    }

    int forgetOlderThan(Duration age) {
        return store.deleteOlderThan(Instant.now().minus(age));
    }
}
