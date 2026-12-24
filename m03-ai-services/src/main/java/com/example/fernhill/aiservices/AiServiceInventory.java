package com.example.fernhill.aiservices;

import dev.langchain4j.service.spring.event.AiServiceRegisteredEvent;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.ApplicationListener;
import org.springframework.stereotype.Component;

@Component
class AiServiceInventory implements ApplicationListener<AiServiceRegisteredEvent> {

    private static final Logger log = LoggerFactory.getLogger(AiServiceInventory.class);
    private final List<String> names = new CopyOnWriteArrayList<>();

    @Override
    public void onApplicationEvent(AiServiceRegisteredEvent event) {
        names.add(event.aiServiceClass().getSimpleName());
        log.info("AI Service {} registered, {} tool(s)",
                event.aiServiceClass().getSimpleName(), event.toolSpecifications().size());
    }

    List<String> names() {
        return List.copyOf(names);
    }
}
