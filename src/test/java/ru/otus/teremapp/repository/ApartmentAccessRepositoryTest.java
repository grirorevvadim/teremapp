package ru.otus.teremapp.repository;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jdbc.test.autoconfigure.DataJdbcTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.otus.teremapp.PostgresTestcontainersConfiguration;
import ru.otus.teremapp.TestData;
import ru.otus.teremapp.dto.ApartmentAccessResponse;
import ru.otus.teremapp.model.ApartmentAccess;
import ru.otus.teremapp.model.Role;

import javax.sql.DataSource;
import java.time.Duration;
import java.time.Instant;

import static org.assertj.core.api.Assertions.assertThat;

@DataJdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestcontainersConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class ApartmentAccessRepositoryTest {

    @Autowired
    private ApartmentAccessRepository repository;

    @Autowired
    private DataSource dataSource;

    private TestData data;
    private long owner;
    private long tenant;
    private long house;
    private long apartment;
    private long otherApartment;

    @BeforeEach
    void setUp() {
        data = new TestData(dataSource);
        long manager = data.user("manager@test", Role.MANAGER);
        owner = data.user("owner@test", Role.USER);
        tenant = data.user("tenant@test", Role.USER);
        house = data.house("Main st, 1", manager);
        apartment = data.apartment(house, 1, owner);
        otherApartment = data.apartment(house, 2, owner);
    }

    @Test
    void activeAccessIsDetectedOnlyForTheGrantedApartment() {
        data.apartmentAccess(apartment, tenant, owner, Instant.now().plus(Duration.ofDays(30)));

        assertThat(repository.hasActiveAccess(apartment, tenant)).isTrue();
        assertThat(repository.hasActiveAccess(otherApartment, tenant)).isFalse();
        assertThat(repository.hasActiveAccess(apartment, owner)).isFalse();
    }

    @Test
    void expiredAccessIsNotActive() {
        data.apartmentAccess(apartment, tenant, owner, Instant.now().minus(Duration.ofDays(1)));

        assertThat(repository.hasActiveAccess(apartment, tenant)).isFalse();
        assertThat(repository.isTenantInHouse(house, tenant)).isFalse();
    }

    @Test
    void tenantInHouseIsDetectedThroughAnyApartment() {
        data.apartmentAccess(otherApartment, tenant, owner, Instant.now().plus(Duration.ofDays(30)));
        long anotherHouse = data.house("Other st, 2", data.user("other-manager@test", Role.MANAGER));

        assertThat(repository.isTenantInHouse(house, tenant)).isTrue();
        assertThat(repository.isTenantInHouse(anotherHouse, tenant)).isFalse();
        assertThat(repository.isTenantInHouse(house, owner)).isFalse();
    }

    @Test
    void savesUpdatesAndFindsAccess() {
        Instant now = Instant.now();
        ApartmentAccess saved = repository.save(new ApartmentAccess(null, apartment, tenant, owner, now, now.plus(Duration.ofDays(30))));

        assertThat(saved.id()).isNotNull();
        assertThat(repository.existsByApartmentIdAndUserId(apartment, tenant)).isTrue();

        Instant renewed = now.plus(Duration.ofDays(90));
        repository.save(new ApartmentAccess(saved.id(), apartment, tenant, owner, now, renewed));

        assertThat(repository.findByApartmentId(apartment)).hasSize(1);
        assertThat(repository.findByApartmentIdAndUserId(apartment, tenant).orElseThrow().expiresAt())
                .isCloseTo(renewed, org.assertj.core.api.Assertions.within(1, java.time.temporal.ChronoUnit.SECONDS));
    }

    @Test
    void tenantViewsContainUserDetailsOfOnlyThatApartment() {
        long second = data.user("second@test", Role.USER);
        Instant expires = Instant.now().plus(Duration.ofDays(30));
        data.apartmentAccess(apartment, tenant, owner, expires);
        data.apartmentAccess(apartment, second, owner, expires);
        data.apartmentAccess(otherApartment, second, owner, expires);

        assertThat(repository.findTenantViews(apartment))
                .extracting(ApartmentAccessResponse::email)
                .containsExactlyInAnyOrder("tenant@test", "second@test");
        assertThat(repository.findTenantViews(apartment))
                .filteredOn(view -> view.userId().equals(tenant))
                .singleElement()
                .extracting(ApartmentAccessResponse::fullName)
                .isEqualTo("User tenant@test");
    }

    @Test
    void deletesAccessOfSingleTenantAndReportsCount() {
        Instant expires = Instant.now().plus(Duration.ofDays(30));
        data.apartmentAccess(apartment, tenant, owner, expires);
        data.apartmentAccess(otherApartment, tenant, owner, expires);

        assertThat(repository.deleteByApartmentIdAndUserId(apartment, tenant)).isEqualTo(1);
        assertThat(repository.deleteByApartmentIdAndUserId(apartment, tenant)).isZero();
        assertThat(repository.existsByApartmentIdAndUserId(otherApartment, tenant)).isTrue();
    }
}
