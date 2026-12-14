package ru.otus.teremapp.controller;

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

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HouseController.class)
@Import(SecurityConfig.class)
class HouseControllerTest {

    private static final String BEARER = "Bearer valid-token";

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ConnectionService connectionService;

    @MockitoBean
    private JwtService jwtService;

    @BeforeEach
    void authenticateAsUser20() {
        when(jwtService.getId("valid-token")).thenReturn(20L);
    }

    @Test
    void returnsConnectionsOfHouse() throws Exception {
        when(connectionService.getForHouse(20L, 1L)).thenReturn(List.of(
                new ConnectionView(1L, "Water", "Vodokanal", "HOUSE"),
                new ConnectionView(2L, "Heating", "Teploset", "HOUSE")));

        mockMvc.perform(get("/houses/1/connections").header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].serviceName").value("Water"))
                .andExpect(jsonPath("$[1].serviceName").value("Heating"))
                .andExpect(jsonPath("$[1].providerName").value("Teploset"))
                .andExpect(jsonPath("$[*].level").value(everyItem(is("HOUSE"))));
    }

    @Test
    void returns404WithErrorBodyWhenHouseIsNotAccessible() throws Exception {
        when(connectionService.getForHouse(20L, 1L)).thenThrow(new NotFoundException("House not found"));

        mockMvc.perform(get("/houses/1/connections").header("Authorization", BEARER))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("House not found"));
    }

    @Test
    void returns401WhenTokenIsMissing() throws Exception {
        mockMvc.perform(get("/houses/1/connections"))
                .andExpect(status().isUnauthorized());

        verifyNoInteractions(connectionService);
    }

    @Test
    void returns400WhenHouseIdIsNotNumeric() throws Exception {
        mockMvc.perform(get("/houses/abc/connections").header("Authorization", BEARER))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(connectionService);
    }
}
