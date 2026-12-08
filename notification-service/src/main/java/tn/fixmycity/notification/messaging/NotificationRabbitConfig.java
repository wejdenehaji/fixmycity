package tn.fixmycity.notification.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class NotificationRabbitConfig {
    public static final String QUEUE = "notification-service.events";

    @Bean
    Queue notificationEventsQueue() { return new Queue(QUEUE, true); }

    @Bean
    Binding bindAllEvents(TopicExchange eventsExchange) {
        return BindingBuilder.bind(notificationEventsQueue()).to(eventsExchange).with("#");
    }
}
