package ru.otus.teremapp.controller;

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
import ru.otus.teremapp.service.ConnectionService;
import ru.otus.teremapp.service.JwtService;

import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ConnectionController.class)
@Import(SecurityConfig.class)
class ConnectionControllerTest {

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
    void updatesConnection() throws Exception {
        when(connectionService.update(10L, 33L, new ConnectionRequest("Fiber", 7L)))
                .thenReturn(new ConnectionResponse(33L, "Fiber", "Inet", "+7 111", "inet@test", ConnectionLevel.APARTMENT));

        mockMvc.perform(put("/connections/33")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceName\":\"Fiber\",\"providerId\":7}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(33))
                .andExpect(jsonPath("$.serviceName").value("Fiber"))
                .andExpect(jsonPath("$.providerName").value("Inet"))
                .andExpect(jsonPath("$.level").value("APARTMENT"));

        verify(connectionService).update(10L, 33L, new ConnectionRequest("Fiber", 7L));
    }

    @Test
    void rejectsUpdateWithoutRequiredFields() throws Exception {
        mockMvc.perform(put("/connections/33")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceName\":\"\",\"providerId\":null}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        verifyNoInteractions(connectionService);
    }

    @Test
    void rejectsServiceNameLongerThanColumnLimit() throws Exception {
        mockMvc.perform(put("/connections/33")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceName\":\"%s\",\"providerId\":7}".formatted("x".repeat(101))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.error").exists());

        verifyNoInteractions(connectionService);
    }

    @Test
    void deletesConnectionAndReturnsNoContent() throws Exception {
        mockMvc.perform(delete("/connections/33").header("Authorization", BEARER))
                .andExpect(status().isNoContent());

        verify(connectionService).delete(10L, 33L);
    }

    @Test
    void rejectsUpdateWithoutToken() throws Exception {
        mockMvc.perform(put("/connections/33")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceName\":\"Fiber\",\"providerId\":7}"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(connectionService);
    }
}
