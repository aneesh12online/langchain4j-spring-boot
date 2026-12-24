package com.example.fernhill.streaming;

import dev.langchain4j.service.SystemMessage;
import dev.langchain4j.service.TokenStream;
import dev.langchain4j.service.spring.AiService;
import reactor.core.publisher.Flux;

@AiService
@SystemMessage("You give short, practical advice about looking after a bicycle.")
public interface AdviceAssistant {

    Flux<String> stream(String question);

    TokenStream streamWithEvents(String question);
}
