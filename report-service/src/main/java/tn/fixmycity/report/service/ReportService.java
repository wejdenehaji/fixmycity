package tn.fixmycity.report.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;
import tn.fixmycity.report.common.ApiException;
import tn.fixmycity.report.common.CurrentUser;
import tn.fixmycity.report.common.EventPublisher;
import tn.fixmycity.report.common.Governorates;
import tn.fixmycity.report.dto.ReportDto;
import tn.fixmycity.report.dto.ReportForm;
import tn.fixmycity.report.model.Report;
import tn.fixmycity.report.repo.ReportRepository;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;

@Service
@Slf4j
public class ReportService {
    private final ReportRepository reports;
    private final EventPublisher events;
    private final Path uploadDir;

    public ReportService(ReportRepository reports, EventPublisher events, @Value("${app.upload-dir}") String dir) {
        this.reports = reports;
        this.events = events;
        this.uploadDir = Path.of(dir).toAbsolutePath().normalize();
    }

    public ReportDto create(CurrentUser user, ReportForm f) {
        Governorates.Gov gov = Governorates.find(f.getGovernorate());
        if (gov == null) throw ApiException.badRequest("Unknown governorate");
        if ((f.getLatitude() == null) != (f.getLongitude() == null)) throw ApiException.badRequest("Provide both latitude and longitude, or neither");
        if (f.getLatitude() != null && (f.getLatitude() < 30 || f.getLatitude() > 38 || f.getLongitude() < 7 || f.getLongitude() > 12.5))
            throw ApiException.badRequest("Coordinates are outside Tunisia");

        Report r = new Report();
        r.setCitizenId(user.id());
        r.setCategory(f.getCategory());
        r.setTitle(f.getTitle().trim());
        r.setDescription(f.getDescription().trim());
        r.setGovernorate(gov.name());
        r.setDelegation(f.getDelegation().trim());
        r.setNeighborhood(f.getNeighborhood().trim());
        r.setStreet(f.getStreet() == null || f.getStreet().isBlank() ? null : f.getStreet().trim());
        r.setLatitude(f.getLatitude());
        r.setLongitude(f.getLongitude());
        r.setPhotoFile(storePhoto(f.getPhoto()));
        reports.save(r);

        events.publish("ReportCreated", "report.created", EventPublisher.map(
                "reportId", r.getId(), "citizenId", r.getCitizenId(), "category", r.getCategory().name(),
                "title", r.getTitle(), "description", r.getDescription(), "governorate", r.getGovernorate(),
                "delegation", r.getDelegation(), "neighborhood", r.getNeighborhood(), "street", r.getStreet(),
                "latitude", r.getLatitude(), "longitude", r.getLongitude(), "photoUrl", photoUrl(r),
                "recipientUserIds", List.of(r.getCitizenId())));
        return toDto(r);
    }

    public List<ReportDto> mine(CurrentUser user) {
        return reports.findByCitizenIdOrderByCreatedAtDesc(user.id()).stream().map(this::toDto).toList();
    }

    public Path resolvePhoto(String name) {
        if (!name.matches("[a-f0-9\\-]{36}\\.(jpg|png|webp)")) throw ApiException.notFound("Photo not found");
        Path p = uploadDir.resolve(name).normalize();
        if (!p.startsWith(uploadDir) || !Files.exists(p)) throw ApiException.notFound("Photo not found");
        return p;
    }

    private String storePhoto(MultipartFile photo) {
        if (photo == null || photo.isEmpty()) return null;
        String ext = switch (String.valueOf(photo.getContentType())) {
            case "image/jpeg" -> "jpg";
            case "image/png" -> "png";
            case "image/webp" -> "webp";
            default -> throw ApiException.badRequest("Photo must be a JPEG, PNG or WebP image");
        };
        String name = UUID.randomUUID() + "." + ext;
        try {
            Files.createDirectories(uploadDir);
            photo.transferTo(uploadDir.resolve(name));
        } catch (IOException e) {
            log.error("Could not store photo", e);
            throw new ApiException(org.springframework.http.HttpStatus.INTERNAL_SERVER_ERROR, "Could not store the photo");
        }
        return name;
    }

    private String photoUrl(Report r) { return r.getPhotoFile() == null ? null : "/api/reports/photos/" + r.getPhotoFile(); }

    private ReportDto toDto(Report r) {
        return new ReportDto(r.getId(), r.getCategory(), r.getTitle(), r.getDescription(), r.getGovernorate(), r.getDelegation(),
                r.getNeighborhood(), r.getStreet(), r.getLatitude(), r.getLongitude(), photoUrl(r), r.getStatus(), r.getIncidentId(), r.getCreatedAt());
    }
}
