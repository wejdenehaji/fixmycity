package tn.fixmycity.organization.contract;

import io.restassured.module.mockmvc.RestAssuredMockMvc;
import org.junit.jupiter.api.BeforeEach;
import org.mockito.Mockito;
import tn.fixmycity.organization.dto.Dtos.RoutingDto;
import tn.fixmycity.organization.service.OrganizationService;
import tn.fixmycity.organization.web.OrganizationController;

public abstract class BaseContractTest {
    @BeforeEach
    void setup() {
        OrganizationService service = Mockito.mock(OrganizationService.class);
        Mockito.when(service.routing("INTERNET")).thenReturn(new RoutingDto(3L, "Tunisie Telecom", "INTERNET"));
        RestAssuredMockMvc.standaloneSetup(new OrganizationController(service));
    }
}
