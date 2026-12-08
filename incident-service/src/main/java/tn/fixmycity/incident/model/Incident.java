package tn.fixmycity.incident.model;

import jakarta.persistence.*;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

import java.time.Instant;

@Entity
@Table(name = "incidents", indexes = {@Index(columnList = "organizationId"), @Index(columnList = "status"), @Index(columnList = "governorate")})
@Getter @Setter @NoArgsConstructor
public class Incident {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private Category category;
    @Column(nullable = false)
    private String title;
    @Column(length = 2000)
    private String description;
    @Column(nullable = false)
    private String governorate;
    private String delegation;
    private String neighborhood;
    private String street;
    private Double exactLatitude;
    private Double exactLongitude;
    private Double publicLatitude;
    private Double publicLongitude;
    private boolean approximateLocation;
    private String photoUrl;
    @Enumerated(EnumType.STRING) @Column(nullable = false)
    private Status status = Status.REPORTED;
    private Long organizationId;
    private String organizationName;
    private Long assignedTechnicianId;
    private String assignedTechnicianName;
    private int reportCount;
    private int confirmationCount;
    @Column(nullable = false)
    private Instant createdAt = Instant.now();
    private Instant updatedAt = Instant.now();
    private Instant resolvedAt;
}
