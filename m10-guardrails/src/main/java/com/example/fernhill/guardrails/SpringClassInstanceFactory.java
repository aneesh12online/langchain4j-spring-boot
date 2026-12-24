package com.example.fernhill.guardrails;

import dev.langchain4j.spi.classloading.ClassInstanceFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.context.ApplicationContext;
import org.springframework.context.ApplicationContextAware;
import org.springframework.stereotype.Component;

/**
 * Lets classes named in LangChain4j annotations, such as guardrails, be Spring beans.
 * Registered in META-INF/services/dev.langchain4j.spi.classloading.ClassInstanceFactory.
 */
public class SpringClassInstanceFactory implements ClassInstanceFactory {

    private static volatile ApplicationContext context;

    @Override
    public <T> T getInstanceOfClass(Class<T> type) {
        ApplicationContext current = context;
        if (current == null) {
            return BeanUtils.instantiateClass(type);
        }
        return current.getBeanProvider(type).getIfAvailable(() -> BeanUtils.instantiateClass(type));
    }

    @Component
    static class ContextHolder implements ApplicationContextAware {

        @Override
        public void setApplicationContext(ApplicationContext applicationContext) {
            context = applicationContext;
        }
    }
}
