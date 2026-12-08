package tn.fixmycity.report.web;

import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.CacheControl;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.oauth2.jwt.Jwt;
import org.springframework.web.bind.annotation.*;
import tn.fixmycity.report.common.CurrentUser;
import tn.fixmycity.report.dto.ReportDto;
import tn.fixmycity.report.dto.ReportForm;
import tn.fixmycity.report.service.ReportService;

import java.nio.file.Path;
import java.time.Duration;
import java.util.List;

@RestController
@RequestMapping("/api/reports")
@RequiredArgsConstructor
public class ReportController {
    private final ReportService service;

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @PreAuthorize("hasRole('CITIZEN')")
    @ResponseStatus(HttpStatus.CREATED)
    public ReportDto create(@Valid @ModelAttribute ReportForm form, @AuthenticationPrincipal Jwt jwt) {
        return service.create(CurrentUser.from(jwt), form);
    }

    @GetMapping("/mine")
    @PreAuthorize("hasRole('CITIZEN')")
    public List<ReportDto> mine(@AuthenticationPrincipal Jwt jwt) { return service.mine(CurrentUser.from(jwt)); }

    @GetMapping("/photos/{name:.+}")
    public ResponseEntity<Resource> photo(@PathVariable String name) {
        Path p = service.resolvePhoto(name);
        MediaType type = name.endsWith(".png") ? MediaType.IMAGE_PNG : name.endsWith(".webp") ? MediaType.parseMediaType("image/webp") : MediaType.IMAGE_JPEG;
        return ResponseEntity.ok().contentType(type).cacheControl(CacheControl.maxAge(Duration.ofDays(7))).body(new FileSystemResource(p));
    }
}
