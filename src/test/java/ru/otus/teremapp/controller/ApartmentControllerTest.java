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
import ru.otus.teremapp.dto.ConnectionLevel;
import ru.otus.teremapp.dto.ConnectionRequest;
import ru.otus.teremapp.dto.ConnectionResponse;
import ru.otus.teremapp.exception.NotFoundException;
import ru.otus.teremapp.service.ConnectionService;
import ru.otus.teremapp.service.JwtService;

import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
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
}
