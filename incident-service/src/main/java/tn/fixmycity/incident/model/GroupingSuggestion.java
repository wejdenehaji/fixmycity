package tn.fixmycity.incident.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "grouping_suggestions", indexes = @Index(columnList = "citizenId"))
@Getter @Setter @NoArgsConstructor
public class GroupingSuggestion {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long reportId;
    @Column(nullable = false)
    private Long citizenId;
    @Column(nullable = false)
    private Long candidateIncidentId;
    private Double distanceKm;
    private String reportTitle;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private SuggestionStatus status = SuggestionStatus.PENDING;
    @Column(columnDefinition = "text", nullable = false)
    private String payload;
    private Instant createdAt = Instant.now();
}
