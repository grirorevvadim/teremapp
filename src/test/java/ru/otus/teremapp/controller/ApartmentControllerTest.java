package ru.otus.teremapp.controller;

import io.jsonwebtoken.JwtException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.otus.teremapp.config.SecurityConfig;
import ru.otus.teremapp.dto.ConnectionView;
import ru.otus.teremapp.exception.NotFoundException;
import ru.otus.teremapp.service.ConnectionService;
import ru.otus.teremapp.service.JwtService;

import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
                new ConnectionView(1L, "Water", "Vodokanal", "HOUSE"),
                new ConnectionView(2L, "Internet", "Inet", "APARTMENT")));

        mockMvc.perform(get("/apartments/5/connections").header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].serviceName").value("Water"))
                .andExpect(jsonPath("$[0].providerName").value("Vodokanal"))
                .andExpect(jsonPath("$[0].level").value("HOUSE"))
                .andExpect(jsonPath("$[1].level").value("APARTMENT"));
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
