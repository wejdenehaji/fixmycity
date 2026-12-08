package tn.fixmycity.incident.common;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.core.MessageBuilder;
import org.springframework.amqp.core.MessageProperties;
import org.springframework.amqp.rabbit.core.RabbitTemplate;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.LinkedHashMap;
import java.util.Map;

@Component
public class EventPublisher {
    private static final Logger log = LoggerFactory.getLogger(EventPublisher.class);
    private final RabbitTemplate rabbit;
    private final ObjectMapper mapper;

    public EventPublisher(RabbitTemplate rabbit, ObjectMapper mapper) { this.rabbit = rabbit; this.mapper = mapper; }

    public static Map<String, Object> map(Object... kv) {
        Map<String, Object> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) m.put((String) kv[i], kv[i + 1]);
        return m;
    }

    public void publish(String type, String routingKey, Map<String, Object> payload) {
        Map<String, Object> body = new LinkedHashMap<>(payload);
        body.put("eventType", type);
        body.put("occurredAt", Instant.now().toString());
        try {
            Message msg = MessageBuilder.withBody(mapper.writeValueAsBytes(body))
                    .setContentType(MessageProperties.CONTENT_TYPE_JSON).build();
            rabbit.send(Events.EXCHANGE, routingKey, msg);
            log.info("Published event {} [{}]", type, routingKey);
        } catch (Exception e) {
            log.error("Could not publish event {}", type, e);
        }
    }
}
