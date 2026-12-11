package ru.otus.teremapp.controller;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;
import ru.otus.teremapp.config.TempSecurityConfig;
import ru.otus.teremapp.dto.ConnectionView;
import ru.otus.teremapp.exception.NotFoundException;
import ru.otus.teremapp.service.ConnectionService;

import java.util.List;

import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(ApartmentController.class)
@Import(TempSecurityConfig.class)
class ApartmentControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ConnectionService connectionService;

    @Test
    void returnsConnectionsOfApartment() throws Exception {
        when(connectionService.getForApartment(10L, 5L)).thenReturn(List.of(
                new ConnectionView(1L, "Water", "Vodokanal", "HOUSE"),
                new ConnectionView(2L, "Internet", "Inet", "APARTMENT")));

        mockMvc.perform(get("/apartments/5/connections").header("X-User-Id", 10))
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

        mockMvc.perform(get("/apartments/5/connections").header("X-User-Id", 10))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());
    }

    @Test
    void returns404WithErrorBodyWhenApartmentIsNotAccessible() throws Exception {
        when(connectionService.getForApartment(10L, 5L)).thenThrow(new NotFoundException("Apartment not found"));

        mockMvc.perform(get("/apartments/5/connections").header("X-User-Id", 10))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Apartment not found"));
    }

    @Test
    void returns400WhenUserHeaderIsMissing() throws Exception {
        mockMvc.perform(get("/apartments/5/connections"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(connectionService);
    }

    @Test
    void returns400WhenUserHeaderIsNotNumeric() throws Exception {
        mockMvc.perform(get("/apartments/5/connections").header("X-User-Id", "abc"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(connectionService);
    }

    @Test
    void returns400WhenApartmentIdIsNotNumeric() throws Exception {
        mockMvc.perform(get("/apartments/abc/connections").header("X-User-Id", 10))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(connectionService);
    }
}
