package ru.otus.teremapp;

import com.jayway.jsonpath.JsonPath;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.otus.teremapp.model.Role;
import ru.otus.teremapp.service.JwtService;

import javax.sql.DataSource;

import static org.hamcrest.Matchers.containsInAnyOrder;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(PostgresTestcontainersConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
@Transactional
class ConnectionsApiIntegrationTest {

    private static final String PASSWORD = "secret";

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private DataSource dataSource;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Autowired
    private JwtService jwtService;

    private long managerId;
    private long ownerId;
    private long neighbourId;
    private long houseId;
    private long apartmentId;

    @BeforeEach
    void setUp() {
        TestData data = new TestData(dataSource);
        String hash = passwordEncoder.encode(PASSWORD);
        managerId = data.user("manager@test", Role.MANAGER, hash);
        ownerId = data.user("owner@test", Role.USER, hash);
        neighbourId = data.user("neighbour@test", Role.USER, hash);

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

    private String bearer(long userId) {
        return "Bearer " + jwtService.createToken(userId);
    }

    private String loginBody(String email, String password) {
        return "{\"email\": \"%s\", \"password\": \"%s\"}".formatted(email, password);
    }

    @Test
    void loginReturnsTokenThatGrantsAccess() throws Exception {
        String response = mockMvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("owner@test", PASSWORD)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andReturn().getResponse().getContentAsString();
        String token = JsonPath.read(response, "$.token");

        mockMvc.perform(get("/apartments/{id}/connections", apartmentId).header("Authorization", "Bearer " + token))
                .andExpect(status().isOk());
    }

    @Test
    void loginRejectsWrongPassword() throws Exception {
        mockMvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("owner@test", "wrong")))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Invalid credentials"));
    }

    @Test
    void loginRejectsUnknownEmail() throws Exception {
        mockMvc.perform(post("/login").contentType(MediaType.APPLICATION_JSON)
                        .content(loginBody("nobody@test", PASSWORD)))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.error").value("Invalid credentials"));
    }

    @Test
    void ownerSeesOwnApartmentAndHouseConnections() throws Exception {
        mockMvc.perform(get("/apartments/{id}/connections", apartmentId).header("Authorization", bearer(ownerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].serviceName").value(containsInAnyOrder("Water", "Heating", "Internet")))
                .andExpect(jsonPath("$[*].providerName").value(containsInAnyOrder("Vodokanal", "Teploset", "Inet")))
                .andExpect(jsonPath("$[*].level").value(containsInAnyOrder("HOUSE", "HOUSE", "APARTMENT")));
    }

    @Test
    void neighbourCannotSeeSomeoneElsesApartment() throws Exception {
        mockMvc.perform(get("/apartments/{id}/connections", apartmentId).header("Authorization", bearer(neighbourId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Apartment not found"));
    }

    @Test
    void unknownApartmentIsNotFound() throws Exception {
        mockMvc.perform(get("/apartments/{id}/connections", Long.MAX_VALUE).header("Authorization", bearer(ownerId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("Apartment not found"));
    }

    @Test
    void managerSeesHouseConnections() throws Exception {
        mockMvc.perform(get("/houses/{id}/connections", houseId).header("Authorization", bearer(managerId)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[*].serviceName").value(containsInAnyOrder("Water", "Heating")))
                .andExpect(jsonPath("$[*].level").value(containsInAnyOrder("HOUSE", "HOUSE")));
    }

    @Test
    void apartmentOwnerCannotSeeHouseConnectionsDirectly() throws Exception {
        mockMvc.perform(get("/houses/{id}/connections", houseId).header("Authorization", bearer(ownerId)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.error").value("House not found"));
    }

    @Test
    void requestWithoutTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get("/houses/{id}/connections", houseId))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void requestWithTamperedTokenIsUnauthorized() throws Exception {
        mockMvc.perform(get("/houses/{id}/connections", houseId)
                        .header("Authorization", bearer(managerId) + "x"))
                .andExpect(status().isUnauthorized());
    }
}
