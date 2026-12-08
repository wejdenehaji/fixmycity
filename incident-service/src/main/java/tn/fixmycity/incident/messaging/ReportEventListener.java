package tn.fixmycity.incident.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.fixmycity.incident.service.IncidentService;

import java.io.IOException;

@Component
@RequiredArgsConstructor
@Slf4j
public class ReportEventListener {
    private final IncidentService service;
    private final ObjectMapper mapper;

    @RabbitListener(queues = IncidentRabbitConfig.QUEUE)
    public void onReportCreated(Message message) throws IOException {
        JsonNode n = mapper.readTree(message.getBody());
        log.info("Consumed ReportCreated for report {}", n.path("reportId").asLong());
        service.handleReportCreated(n);
    }
}
