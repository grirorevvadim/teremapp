package ru.otus.teremapp.controller;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.otus.teremapp.config.SecurityConfig;
import ru.otus.teremapp.dto.ProviderView;
import ru.otus.teremapp.service.JwtService;
import ru.otus.teremapp.service.ProviderService;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ProviderController.class)
@Import(SecurityConfig.class)
class ProviderControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProviderService providerService;

    @MockitoBean
    private JwtService jwtService;

    @BeforeEach
    void authenticate() {
        when(jwtService.getId("valid-token")).thenReturn(10L);
    }

    @Test
    void returnsProviders() throws Exception {
        when(providerService.getProviders()).thenReturn(List.of(
                new ProviderView(1L, "Vodokanal", "+7 000", "vodokanal@test")));

        mockMvc.perform(get("/providers").header("Authorization", "Bearer valid-token"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Vodokanal"))
                .andExpect(jsonPath("$[0].phone").value("+7 000"))
                .andExpect(jsonPath("$[0].email").value("vodokanal@test"));
    }

    @Test
    void requiresAuthentication() throws Exception {
        mockMvc.perform(get("/providers"))
                .andExpect(status().isUnauthorized());
    }
}
