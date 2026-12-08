package tn.fixmycity.notification.dto;

import java.time.Instant;

public record NotificationDto(Long id, Long userId, Long organizationId, String type, String title, String message,
                              Long incidentId, boolean read, Instant createdAt) {}
