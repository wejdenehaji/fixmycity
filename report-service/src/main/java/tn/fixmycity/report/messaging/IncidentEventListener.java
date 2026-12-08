package tn.fixmycity.report.messaging;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.core.Message;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.stereotype.Component;
import tn.fixmycity.report.model.ReportStatus;
import tn.fixmycity.report.repo.ReportRepository;

import java.io.IOException;

@Component
@RequiredArgsConstructor
@Slf4j
public class IncidentEventListener {
    private final ReportRepository reports;
    private final ObjectMapper mapper;

    @RabbitListener(queues = ReportRabbitConfig.QUEUE)
    public void on(Message message) throws IOException {
        JsonNode n = mapper.readTree(message.getBody());
        String type = n.path("eventType").asText();
        long reportId = n.path("reportId").asLong();
        reports.findById(reportId).ifPresent(r -> {
            switch (type) {
                case "IncidentCreated", "ReportLinkedToIncident" -> {
                    r.setStatus(ReportStatus.LINKED);
                    r.setIncidentId(n.path("incidentId").asLong());
                }
                case "ReportGroupingSuggested" -> r.setStatus(ReportStatus.PENDING_ASSOCIATION);
                default -> { return; }
            }
            reports.save(r);
            log.info("Report {} -> {} ({})", reportId, r.getStatus(), type);
        });
    }
}
