package com.example.fernhill.observability;

import dev.langchain4j.model.chat.listener.ChatModelListener;
import dev.langchain4j.model.chat.listener.ChatModelResponseContext;
import dev.langchain4j.model.output.TokenUsage;
import io.micrometer.core.instrument.MeterRegistry;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;

/** Counts estimated cost. The invoice of the provider is the truth, this is the early warning. */
@Component
class CostListener implements ChatModelListener {

    private static final double MILLION = 1_000_000;

    private final MeterRegistry meters;
    private final double inputPrice;
    private final double outputPrice;

    CostListener(MeterRegistry meters,
                 @Value("${fernhill.ai.input-price}") double inputPrice,
                 @Value("${fernhill.ai.output-price}") double outputPrice) {
        this.meters = meters;
        this.inputPrice = inputPrice;
        this.outputPrice = outputPrice;
    }

    @Override
    public void onResponse(ChatModelResponseContext context) {
        TokenUsage usage = context.chatResponse().tokenUsage();
        String model = context.chatRequest().parameters().modelName();
        if (usage == null || usage.inputTokenCount() == null || usage.outputTokenCount() == null) {
            meters.counter("fernhill.ai.calls.without.usage", "model", model).increment();
            return;
        }
        double cost = (usage.inputTokenCount() * inputPrice + usage.outputTokenCount() * outputPrice) / MILLION;
        meters.counter("fernhill.ai.cost", "model", model).increment(cost);
    }
}
