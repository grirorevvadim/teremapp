package ru.otus.teremapp.config;

import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Component;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;
import ru.otus.teremapp.dto.ConnectionChangedEvent;

@Component
@ConditionalOnProperty(name = "app.events.enabled", havingValue = "true", matchIfMissing = true)
public class ConnectionEventPublisher {
    private final RabbitTemplate rabbit;

    public ConnectionEventPublisher(RabbitTemplate rabbit) { this.rabbit = rabbit; }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    public void on(ConnectionChangedEvent e) {
        rabbit.convertAndSend(RabbitConfig.EXCHANGE, RabbitConfig.KEY, e);
    }
}
