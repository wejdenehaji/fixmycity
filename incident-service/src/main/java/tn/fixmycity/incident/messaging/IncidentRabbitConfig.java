package tn.fixmycity.incident.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class IncidentRabbitConfig {
    public static final String QUEUE = "incident-service.report-created";

    @Bean
    Queue incidentReportCreatedQueue() { return new Queue(QUEUE, true); }

    @Bean
    Binding bindReportCreated(TopicExchange eventsExchange) {
        return BindingBuilder.bind(incidentReportCreatedQueue()).to(eventsExchange).with("report.created");
    }
}
