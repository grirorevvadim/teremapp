package ru.otus.teremapp;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.otus.teremapp.model.Role;

import javax.sql.DataSource;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Import(PostgresTestcontainersConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
@Transactional
class ConnectionsApiIntegrationTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DataSource dataSource;

    private long managerId;
    private long ownerId;
    private long neighbourId;
    private long houseId;
    private long apartmentId;

    @BeforeEach
    void setUp() {
        TestData data = new TestData(dataSource);
        managerId = data.user("manager@test", Role.MANAGER);
        ownerId = data.user("owner@test", Role.USER);
        neighbourId = data.user("neighbour@test", Role.USER);

        houseId = data.house("Main st, 1", managerId);
        apartmentId = data.apartment(houseId, 1, ownerId);
        long neighbourApartment = data.apartment(houseId, 2, neighbourId);

        long vodokanal = data.provider("Vodokanal");
        long teploset = data.provider("Teploset");
        long inet = data.provider("Inet");
        data.houseConnection(houseId, "Water", vodokanal);
        data.houseConnection(houseId, "Heating", teploset);
        data.apartmentConnection(apartmentId, "Internet", inet);
        data.apartmentConnection(neighbourApartment, "Neighbour TV", inet);
    }

    @Test
    void ownerSeesOwnApartmentAndHouseConnections() throws Exception {
        mockMvc.perform(get("/apartments/{id}/connections", apartmentId).header("X-User-Id", ownerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].serviceName").value(containsInAnyOrder("Water", "Heating", "Internet")))
                .andExpect(jsonPath("$[*].providerName").value(containsInAnyOrder("Vodokanal", "Teploset", "Inet")))
                .andExpect(jsonPath("$[*].level").value(containsInAnyOrder("HOUSE", "HOUSE", "APARTMENT")));
    }

    @Test
    void neighbourCannotSeeSomeoneElsesApartment() throws Exception {
        mockMvc.perform(get("/apartments/{id}/connections", apartmentId).header("X-User-Id", neighbourId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Apartment not found"));
    }

    @Test
    void unknownApartmentIsNotFound() throws Exception {
        mockMvc.perform(get("/apartments/{id}/connections", Long.MAX_VALUE).header("X-User-Id", ownerId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Apartment not found"));
    }

    @Test
    void managerSeesHouseConnections() throws Exception {
        mockMvc.perform(get("/houses/{id}/connections", houseId).header("X-User-Id", managerId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].serviceName").value(containsInAnyOrder("Water", "Heating")))
                .andExpect(jsonPath("$[*].level").value(containsInAnyOrder("HOUSE", "HOUSE")));
    }

    @Test
    void apartmentOwnerCannotSeeHouseConnectionsDirectly() throws Exception {
        mockMvc.perform(get("/houses/{id}/connections", houseId).header("X-User-Id", ownerId))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("House not found"));
    }

    @Test
    void requestWithoutUserHeaderIsRejected() throws Exception {
        mockMvc.perform(get("/houses/{id}/connections", houseId))
                .andExpect(status().isBadRequest());
    }
}
