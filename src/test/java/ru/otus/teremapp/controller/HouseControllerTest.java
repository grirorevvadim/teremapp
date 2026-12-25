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
import ru.otus.teremapp.exception.NotFoundException;
import ru.otus.teremapp.service.ConnectionService;
import ru.otus.teremapp.service.JwtService;

import java.util.List;

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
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
                new ConnectionResponse(1L, "Water", "Vodokanal", "+7 000", "water@test", ConnectionLevel.HOUSE),
                new ConnectionResponse(2L, "Heating", "Teploset", null, null, ConnectionLevel.HOUSE)));

        mockMvc.perform(get("/houses/1/connections").header("Authorization", BEARER))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].serviceName").value("Water"))
                .andExpect(jsonPath("$[1].serviceName").value("Heating"))
                .andExpect(jsonPath("$[1].providerName").value("Teploset"))
                .andExpect(jsonPath("$[0].providerPhone").value("+7 000"))
                .andExpect(jsonPath("$[0].providerEmail").value("water@test"))
                .andExpect(jsonPath("$[*].level").value(everyItem(is("HOUSE"))));
    }

    @Test
    void createsConnectionAndReturns201() throws Exception {
        when(connectionService.createForHouse(20L, 1L, new ConnectionRequest("Gas", 7L)))
                .thenReturn(new ConnectionResponse(9L, "Gas", "Gazprom", null, null, ConnectionLevel.HOUSE));

        mockMvc.perform(post("/houses/1/connections")
                        .header("Authorization", BEARER)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"serviceName\":\"Gas\",\"providerId\":7}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(9))
                .andExpect(jsonPath("$.level").value("HOUSE"));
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
