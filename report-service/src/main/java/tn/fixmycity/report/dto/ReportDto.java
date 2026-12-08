package tn.fixmycity.report.dto;

import tn.fixmycity.report.model.Category;
import tn.fixmycity.report.model.ReportStatus;

import java.time.Instant;

public record ReportDto(Long id, Category category, String title, String description, String governorate, String delegation,
                        String neighborhood, String street, Double latitude, Double longitude, String photoUrl,
                        ReportStatus status, Long incidentId, Instant createdAt) {}
