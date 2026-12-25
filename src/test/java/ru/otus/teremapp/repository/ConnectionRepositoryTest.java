package ru.otus.teremapp.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jdbc.test.autoconfigure.DataJdbcTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.springframework.dao.DuplicateKeyException;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.otus.teremapp.PostgresTestcontainersConfiguration;
import ru.otus.teremapp.TestData;
import ru.otus.teremapp.dto.ConnectionLevel;
import ru.otus.teremapp.dto.ConnectionResponse;
import ru.otus.teremapp.model.Role;

import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.assertj.core.api.Assertions.tuple;

@DataJdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestcontainersConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class ConnectionRepositoryTest {

    @Autowired
    private ConnectionRepository connectionRepository;

    @Autowired
    private DataSource dataSource;

    private long houseId;
    private long apartmentId;
    private long waterId;
    private long heatingId;
    private long internetId;

    @BeforeEach
    void setUp() {
        TestData data = new TestData(dataSource);
        long manager = data.user("manager@test", Role.MANAGER);
        long owner = data.user("owner@test", Role.USER);
        long neighbour = data.user("neighbour@test", Role.USER);
        long otherManager = data.user("other-manager@test", Role.MANAGER);

        houseId = data.house("Main st, 1", manager);
        apartmentId = data.apartment(houseId, 1, owner);
        long neighbourApartment = data.apartment(houseId, 2, neighbour);
        long otherHouse = data.house("Other st, 2", otherManager);
        long otherHouseApartment = data.apartment(otherHouse, 1, owner);

        long vodokanal = data.provider("Vodokanal", "+7 000", "water@test");
        long teploset = data.provider("Teploset");
        long inet = data.provider("Inet");

        waterId = data.houseConnection(houseId, "Water", vodokanal);
        heatingId = data.houseConnection(houseId, "Heating", teploset);
        internetId = data.apartmentConnection(apartmentId, "Internet", inet);
        data.apartmentConnection(neighbourApartment, "Neighbour TV", inet);
        data.houseConnection(otherHouse, "Other water", vodokanal);
        data.apartmentConnection(otherHouseApartment, "Other internet", inet);
    }

    @Test
    void findByHouseReturnsOnlyHouseLevelConnectionsOfThatHouse() {
        assertThat(connectionRepository.findByHouse(houseId))
                .extracting(ConnectionResponse::id, ConnectionResponse::serviceName,
                        ConnectionResponse::providerName, ConnectionResponse::providerPhone,
                        ConnectionResponse::providerEmail, ConnectionResponse::level)
                .containsExactlyInAnyOrder(
                        tuple(waterId, "Water", "Vodokanal", "+7 000", "water@test", ConnectionLevel.HOUSE),
                        tuple(heatingId, "Heating", "Teploset", null, null, ConnectionLevel.HOUSE));
    }

    @Test
    void findByApartmentWithHouseCombinesApartmentAndHouseConnections() {
        assertThat(connectionRepository.findByApartmentWithHouse(apartmentId))
                .extracting(ConnectionResponse::id, ConnectionResponse::serviceName,
                        ConnectionResponse::providerName, ConnectionResponse::providerPhone,
                        ConnectionResponse::providerEmail, ConnectionResponse::level)
                .containsExactlyInAnyOrder(
                        tuple(waterId, "Water", "Vodokanal", "+7 000", "water@test", ConnectionLevel.HOUSE),
                        tuple(heatingId, "Heating", "Teploset", null, null, ConnectionLevel.HOUSE),
                        tuple(internetId, "Internet", "Inet", null, null, ConnectionLevel.APARTMENT));
    }

    @Test
    void findByHouseReturnsEmptyListForHouseWithoutConnections() {
        TestData data = new TestData(dataSource);
        long emptyHouse = data.house("Empty st, 3", data.user("empty-manager@test", Role.MANAGER));

        assertThat(connectionRepository.findByHouse(emptyHouse)).isEmpty();
    }

    @Test
    void findByApartmentWithHouseReturnsEmptyListForUnknownApartment() {
        assertThat(connectionRepository.findByApartmentWithHouse(Long.MAX_VALUE)).isEmpty();
    }

    @Test
    void databaseRejectsDuplicateServiceNameWithinHouse() {
        TestData data = new TestData(dataSource);
        long provider = data.provider("Duplicate check");

        assertThatThrownBy(() -> data.houseConnection(houseId, "Water", provider))
                .isInstanceOf(DuplicateKeyException.class);
    }

    @Test
    void databaseRejectsDuplicateServiceNameWithinApartment() {
        TestData data = new TestData(dataSource);
        long provider = data.provider("Duplicate check");

        assertThatThrownBy(() -> data.apartmentConnection(apartmentId, "Internet", provider))
                .isInstanceOf(DuplicateKeyException.class);
    }
}
