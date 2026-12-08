package tn.fixmycity.report.messaging;

import org.springframework.amqp.core.Binding;
import org.springframework.amqp.core.BindingBuilder;
import org.springframework.amqp.core.Queue;
import org.springframework.amqp.core.TopicExchange;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ReportRabbitConfig {
    public static final String QUEUE = "report-service.incident-events";

    @Bean
    Queue reportIncidentEventsQueue() { return new Queue(QUEUE, true); }

    @Bean
    Binding bindIncidentCreated(TopicExchange eventsExchange) {
        return BindingBuilder.bind(reportIncidentEventsQueue()).to(eventsExchange).with("incident.created");
    }
    @Bean
    Binding bindReportLinked(TopicExchange eventsExchange) {
        return BindingBuilder.bind(reportIncidentEventsQueue()).to(eventsExchange).with("report.linked");
    }
    @Bean
    Binding bindGroupingSuggested(TopicExchange eventsExchange) {
        return BindingBuilder.bind(reportIncidentEventsQueue()).to(eventsExchange).with("report.grouping.suggested");
    }
}
