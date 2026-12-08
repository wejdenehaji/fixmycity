package tn.fixmycity.notification.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.fixmycity.notification.service.NotificationService;

import java.io.IOException;

@Component
@RequiredArgsConstructor
public class EventListener {
    private final NotificationService service;
    private final ObjectMapper mapper;

    @RabbitListener(queues = NotificationRabbitConfig.QUEUE)
    public void on(Message message) throws IOException {
        JsonNode n = mapper.readTree(message.getBody());
        service.handle(n);
    }
}
