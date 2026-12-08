package tn.fixmycity.report.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "reports", indexes = @Index(columnList = "citizenId"))
@Getter @Setter @NoArgsConstructor
public class Report {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(nullable = false)
    private Long citizenId;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private Category category;
    @Column(nullable = false)
    private String title;
    @Column(length = 2000, nullable = false)
    private String description;
    @Column(nullable = false)
    private String governorate;
    private String delegation;
    private String neighborhood;
    private String street;
    private Double latitude;
    private Double longitude;
    private String photoFile;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private ReportStatus status = ReportStatus.SUBMITTED;
    private Long incidentId;
    @Column(nullable = false)
    private Instant createdAt = Instant.now();
}
