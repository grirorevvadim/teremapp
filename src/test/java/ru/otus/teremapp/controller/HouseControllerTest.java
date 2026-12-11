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

import static org.hamcrest.Matchers.everyItem;
import static org.hamcrest.Matchers.is;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(HouseController.class)
@Import(TempSecurityConfig.class)
class HouseControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ConnectionService connectionService;

    @Test
    void returnsConnectionsOfHouse() throws Exception {
        when(connectionService.getForHouse(20L, 1L)).thenReturn(List.of(
                new ConnectionView(1L, "Water", "Vodokanal", "HOUSE"),
                new ConnectionView(2L, "Heating", "Teploset", "HOUSE")));

        mockMvc.perform(get("/houses/1/connections").header("X-User-Id", 20))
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

        mockMvc.perform(get("/houses/1/connections").header("X-User-Id", 20))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("House not found"));
    }

    @Test
    void returns400WhenUserHeaderIsMissing() throws Exception {
        mockMvc.perform(get("/houses/1/connections"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(connectionService);
    }

    @Test
    void returns400WhenHouseIdIsNotNumeric() throws Exception {
        mockMvc.perform(get("/houses/abc/connections").header("X-User-Id", 20))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(connectionService);
    }
}
