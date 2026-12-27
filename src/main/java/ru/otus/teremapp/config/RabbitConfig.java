package ru.otus.teremapp.config;

import org.springframework.amqp.core.*;

import org.springframework.amqp.support.converter.JacksonJsonMessageConverter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;


@Configuration
@ConditionalOnProperty(name = "app.events.enabled", havingValue = "true", matchIfMissing = true)
public class RabbitConfig {
    public static final String EXCHANGE = "teremapp.events";
    public static final String QUEUE = "teremapp.connection-changes";
    public static final String KEY = "connection.changed";

    @Bean
    TopicExchange eventsExchange() { return new TopicExchange(EXCHANGE); }
    @Bean
    Queue connectionQueue() { return QueueBuilder.durable(QUEUE).build(); }
    @Bean
    Binding connectionBinding(Queue connectionQueue, TopicExchange eventsExchange) {
        return BindingBuilder.bind(connectionQueue).to(eventsExchange).with(KEY);
    }
    @Bean
    JacksonJsonMessageConverter messageConverter() {
        return new JacksonJsonMessageConverter("ru.otus.teremapp");
    }
}