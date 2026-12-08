package tn.fixmycity.notification.web;

import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.http.codec.ServerSentEvent;
import org.springframework.web.bind.annotation.*;
import reactor.core.publisher.Flux;
import reactor.core.publisher.Mono;
import reactor.core.scheduler.Schedulers;
import tn.fixmycity.notification.common.CurrentUser;
import tn.fixmycity.notification.common.TokenAuth;
import tn.fixmycity.notification.dto.NotificationDto;
import tn.fixmycity.notification.service.NotificationService;

import java.time.Duration;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/notifications")
@RequiredArgsConstructor
public class NotificationController {
    private final NotificationService service;
    private final TokenAuth auth;

    @GetMapping
    public Mono<List<NotificationDto>> list(@RequestHeader(value = "Authorization", required = false) String header) {
        CurrentUser u = auth.authenticate(header, null);
        return Mono.fromCallable(() -> service.list(u)).subscribeOn(Schedulers.boundedElastic());
    }

    @PostMapping("/{id}/read")
    public Mono<NotificationDto> read(@PathVariable Long id, @RequestHeader(value = "Authorization", required = false) String header) {
        CurrentUser u = auth.authenticate(header, null);
        return Mono.fromCallable(() -> service.markRead(id, u)).subscribeOn(Schedulers.boundedElastic());
    }

    @PostMapping("/read-all")
    public Mono<Map<String, Integer>> readAll(@RequestHeader(value = "Authorization", required = false) String header) {
        CurrentUser u = auth.authenticate(header, null);
        return Mono.fromCallable(() -> Map.of("updated", service.markAllRead(u))).subscribeOn(Schedulers.boundedElastic());
    }

    @GetMapping(path = "/stream", produces = MediaType.TEXT_EVENT_STREAM_VALUE)
    public Flux<ServerSentEvent<NotificationDto>> stream(@RequestHeader(value = "Authorization", required = false) String header,
                                                         @RequestParam(required = false) String token) {
        CurrentUser u = auth.authenticate(header, token);
        Flux<ServerSentEvent<NotificationDto>> live = service.stream()
                .filter(n -> NotificationService.visibleTo(n, u))
                .map(n -> ServerSentEvent.<NotificationDto>builder().id(String.valueOf(n.id())).event("notification").data(n).build());
        Flux<ServerSentEvent<NotificationDto>> ping = Flux.interval(Duration.ofSeconds(15))
                .map(i -> ServerSentEvent.<NotificationDto>builder().comment("keep-alive").build());
        return Flux.concat(Flux.just(ServerSentEvent.<NotificationDto>builder().comment("connected").build()), Flux.merge(live, ping));
    }
}
