package tn.fixmycity.incident.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.cloud.client.loadbalancer.LoadBalanced;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import tn.fixmycity.incident.model.Category;

import java.util.Map;

@Component
@Slf4j
public class OrganizationClient {
    public record Routing(Long organizationId, String name, String category) {}

    private static final Map<Category, Routing> FALLBACK = Map.of(
            Category.ELECTRICITY, new Routing(1L, "STEG", "ELECTRICITY"),
            Category.WATER, new Routing(2L, "SONEDE", "WATER"),
            Category.INTERNET, new Routing(3L, "Tunisie Telecom", "INTERNET"),
            Category.TELECOM, new Routing(4L, "Ooredoo Tunisie", "TELECOM"),
            Category.MUNICIPAL, new Routing(5L, "Municipal Services", "MUNICIPAL"));

    private final RestClient client;

    public OrganizationClient(@LoadBalanced RestClient.Builder builder) {
        this.client = builder.baseUrl("http://organization-service").build();
    }

    public Routing route(Category category) {
        try {
            Routing r = client.get().uri("/api/organizations/routing?category={c}", category.name()).retrieve().body(Routing.class);
            if (r != null && r.organizationId() != null) return r;
        } catch (Exception e) {
            log.warn("organization-service unavailable, using built-in routing for {}: {}", category, e.getMessage());
        }
        return FALLBACK.get(category);
    }
}
