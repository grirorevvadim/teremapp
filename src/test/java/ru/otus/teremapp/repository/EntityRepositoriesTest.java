package ru.otus.teremapp.repository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jdbc.test.autoconfigure.DataJdbcTest;
import org.springframework.boot.jdbc.test.autoconfigure.AutoConfigureTestDatabase;
import org.springframework.context.annotation.Import;
import org.testcontainers.junit.jupiter.Testcontainers;
import ru.otus.teremapp.PostgresTestcontainersConfiguration;
import ru.otus.teremapp.TestData;
import ru.otus.teremapp.model.*;

import javax.sql.DataSource;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * Verifies that the entity records map onto the Flyway schema.
 */
@DataJdbcTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@Import(PostgresTestcontainersConfiguration.class)
@Testcontainers(disabledWithoutDocker = true)
class EntityRepositoriesTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private HouseRepository houseRepository;

    @Autowired
    private ApartmentRepository apartmentRepository;

    @Autowired
    private ProviderRepository providerRepository;

    @Autowired
    private DataSource dataSource;

    @Test
    void savesAndFindsUserByEmail() {
        User saved = userRepository.save(new User(null, "Anna Owner", "anna@test", "hash", Role.USER));

        assertThat(saved.id()).isNotNull();
        assertThat(userRepository.findByEmail("anna@test")).contains(saved);
    }

    @Test
    void findByEmailReturnsEmptyForUnknownEmail() {
        assertThat(userRepository.findByEmail("nobody@test")).isEmpty();
    }

    @Test
    void readsManagerRole() {
        long id = new TestData(dataSource).user("manager@test", Role.MANAGER);

        assertThat(userRepository.findById(id)).get().extracting(User::role).isEqualTo(Role.MANAGER);
    }

    @Test
    void savesAndFindsHouse() {
        long managerId = new TestData(dataSource).user("manager@test", Role.MANAGER);

        House saved = houseRepository.save(new House(null, "Main st, 1", managerId));

        assertThat(houseRepository.findById(saved.id()))
                .contains(new House(saved.id(), "Main st, 1", managerId));
    }

    @Test
    void savesAndFindsApartment() {
        TestData data = new TestData(dataSource);
        long ownerId = data.user("owner@test", Role.USER);
        long houseId = data.house("Main st, 1", data.user("manager@test", Role.MANAGER));

        Apartment saved = apartmentRepository.save(new Apartment(null, 7, houseId, ownerId));

        assertThat(apartmentRepository.findById(saved.id()))
                .contains(new Apartment(saved.id(), 7, houseId, ownerId));
    }

    @Test
    void mapsAllProviderColumns() {
        Provider saved = providerRepository.save(
                new Provider(null, "Vodokanal", "+7 000 000-00-01", "info@vodokanal.example"));

        assertThat(providerRepository.findById(saved.id()))
                .contains(new Provider(saved.id(), "Vodokanal",
                        "+7 000 000-00-01", "info@vodokanal.example"));
    }
}
