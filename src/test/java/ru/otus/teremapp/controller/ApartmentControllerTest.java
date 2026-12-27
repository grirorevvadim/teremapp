package ru.otus.teremapp.controller;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.otus.teremapp.config.SecurityConfig;
import ru.otus.teremapp.dto.ApartmentAccessRequest;
import ru.otus.teremapp.dto.ApartmentAccessResponse;
import ru.otus.teremapp.dto.ConnectionLevel;
import ru.otus.teremapp.dto.ConnectionRequest;
import ru.otus.teremapp.dto.ConnectionResponse;
import ru.otus.teremapp.exception.NotFoundException;
import ru.otus.teremapp.service.ApartmentAccessService;
import ru.otus.teremapp.service.ConnectionService;
import ru.otus.teremapp.service.JwtService;

import java.time.Instant;
import java.util.List;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ApartmentController.class)
@Import(SecurityConfig.class)
class ApartmentControllerTest {

    private static final String BEARER = "Bearer valid-token";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ConnectionService connectionService;

    @MockitoBean
    private ApartmentAccessService apartmentAccessService;

    @MockitoBean
    private JwtService jwtService;

    @BeforeEach
    void authenticateAsUser10() {
        when(jwtService.getId("valid-token")).thenReturn(10L);
    }

    @Test
    void returnsConnectionsOfApartment() throws Exception {
        when(connectionService.getForApartment(10L, 5L)).thenReturn(List.of(
                new ConnectionResponse(1L, "Water", "Vodokanal", "+7 000", "water@test", ConnectionLevel.HOUSE),
                new ConnectionResponse(2L, "Internet", "Inet", null, null, ConnectionLevel.APARTMENT)));

        mockMvc.perform(get("/apartments/5/connections").header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].serviceName").value("Water"))
                .andExpect(jsonPath("$[0].providerName").value("Vodokanal"))
                .andExpect(jsonPath("$[0].providerPhone").value("+7 000"))
                .andExpect(jsonPath("$[0].providerEmail").value("water@test"))
                .andExpect(jsonPath("$[0].level").value("HOUSE"))
                .andExpect(jsonPath("$[1].level").value("APARTMENT"));
    }

    @Test
    void createsConnectionAndReturns201() throws Exception {
        when(connectionService.createForApartment(10L, 5L, new ConnectionRequest("TV", 7L)))
                .thenReturn(new ConnectionResponse(9L, "TV", "Inet", null, null, ConnectionLevel.APARTMENT));

        mockMvc.perform(post("/apartments/5/connections")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceName\":\"TV\",\"providerId\":7}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(9))
                .andExpect(jsonPath("$.level").value("APARTMENT"));
    }

    @Test
    void returnsEmptyListWhenApartmentHasNoConnections() throws Exception {
        when(connectionService.getForApartment(10L, 5L)).thenReturn(List.of());

        mockMvc.perform(get("/apartments/5/connections").header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void returns404WithErrorBodyWhenApartmentIsNotAccessible() throws Exception {
        when(connectionService.getForApartment(10L, 5L)).thenThrow(new NotFoundException("Apartment not found"));

        mockMvc.perform(get("/apartments/5/connections").header("Authorization", BEARER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Apartment not found"));
    }

    @Test
    void returns401WhenTokenIsMissing() throws Exception {
        mockMvc.perform(get("/apartments/5/connections"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(connectionService);
    }

    @Test
    void returns401WhenTokenIsInvalid() throws Exception {
        when(jwtService.getId("bad-token")).thenThrow(new JwtException("invalid"));

        mockMvc.perform(get("/apartments/5/connections").header("Authorization", "Bearer bad-token"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(connectionService);
    }

    @Test
    void returns401WhenAuthorizationSchemeIsNotBearer() throws Exception {
        mockMvc.perform(get("/apartments/5/connections").header("Authorization", "Basic valid-token"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(connectionService);
    }

    @Test
    void returns400WhenApartmentIdIsNotNumeric() throws Exception {
        mockMvc.perform(get("/apartments/abc/connections").header("Authorization", BEARER))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(connectionService);
    }

    @Test
    void returnsTenantsOfApartment() throws Exception {
        Instant granted = Instant.parse("2026-01-01T00:00:00Z");
        when(apartmentAccessService.getTenants(10L, 5L)).thenReturn(List.of(
                new ApartmentAccessResponse(30L, "Tom Tenant", "tom@test", granted, granted.plusSeconds(86400))));

        mockMvc.perform(get("/apartments/5/tenants").header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].userId").value(30))
                .andExpect(jsonPath("$[0].fullName").value("Tom Tenant"))
                .andExpect(jsonPath("$[0].email").value("tom@test"))
                .andExpect(jsonPath("$[0].grantedAt").exists())
                .andExpect(jsonPath("$[0].expiresAt").exists());
    }

    @Test
    void createsTenantAndReturns201() throws Exception {
        Instant granted = Instant.parse("2026-01-01T00:00:00Z");
        when(apartmentAccessService.addTenant(10L, 5L, new ApartmentAccessRequest("tom@test", 30)))
                .thenReturn(new ApartmentAccessResponse(30L, "Tom Tenant", "tom@test", granted, granted.plusSeconds(86400)));

        mockMvc.perform(post("/apartments/5/tenants")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\":\"tom@test\",\"days\":30}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.userId").value(30))
                .andExpect(jsonPath("$.email").value("tom@test"));
    }

    @Test
    void rejectsInvalidTenantRequests() throws Exception {
        for (String body : List.of(
                "{\"email\":\"not-an-email\",\"days\":30}",
                "{\"email\":\"\",\"days\":30}",
                "{\"email\":\"tom@test\",\"days\":29}",
                "{\"email\":\"tom@test\",\"days\":366}")) {
            mockMvc.perform(post("/apartments/5/tenants")
                            .header("Authorization", BEARER)
                            .contentType(MediaType.APPLICATION_JSON)
                            .content(body))
                    .andExpect(status().isBadRequest());
        }

        verifyNoInteractions(apartmentAccessService);
    }

    @Test
    void deletesTenantAndReturns204() throws Exception {
        mockMvc.perform(delete("/apartments/5/tenants/30").header("Authorization", BEARER))
                .andExpect(status().isNoContent());

        verify(apartmentAccessService).deleteTenant(10L, 5L, 30L);
    }

    @Test
    void returns404WhenTenantIsNotFound() throws Exception {
        org.mockito.Mockito.doThrow(new NotFoundException("Tenant wasn't found"))
                .when(apartmentAccessService).deleteTenant(10L, 5L, 30L);

        mockMvc.perform(delete("/apartments/5/tenants/30").header("Authorization", BEARER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Tenant wasn't found"));
    }

    @Test
    void tenantEndpointsRequireAuthentication() throws Exception {
        mockMvc.perform(get("/apartments/5/tenants")).andExpect(status().isUnauthorized());

        verifyNoInteractions(apartmentAccessService);
    }
}
