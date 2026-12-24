package com.example.fernhill.security;

import com.example.fernhill.security.ShopAssistants.FaqAssistant;
import java.util.Locale;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.cache.annotation.EnableCaching;
import org.springframework.stereotype.Service;

@Service
@EnableCaching
class FaqService {

    private final FaqAssistant assistant;

    FaqService(FaqAssistant assistant) {
        this.assistant = assistant;
    }

    /** sync = true: when ten people ask the same thing at once, the model is called once. */
    @Cacheable(cacheNames = "faq", key = "#root.target.normalise(#question)", sync = true)
    public String answer(String question) {
        return assistant.answer(question);
    }

    public String normalise(String question) {
        return question.strip().toLowerCase(Locale.ROOT).replaceAll("\\s+", " ").replaceAll("[?!.]+$", "");
    }
}
