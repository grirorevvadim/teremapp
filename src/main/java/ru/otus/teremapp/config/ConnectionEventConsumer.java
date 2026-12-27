package ru.otus.teremapp.config;

import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import ru.otus.teremapp.dto.ConnectionChangedEvent;

@Slf4j
@Component
@ConditionalOnProperty(name = "app.events.enabled", havingValue = "true", matchIfMissing = true)
public class ConnectionEventConsumer {
    @RabbitListener(queues = RabbitConfig.QUEUE)
    public void handle(ConnectionChangedEvent e) {
        log.info("NOTIFICATION: {} connection '{}' (id={}) by user {}",
                e.eventAction(), e.serviceName(), e.connectionId(), e.actorId());
    }
}
