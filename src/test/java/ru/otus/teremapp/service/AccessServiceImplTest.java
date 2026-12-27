package ru.otus.teremapp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.otus.teremapp.model.Apartment;
import ru.otus.teremapp.model.Connection;
import ru.otus.teremapp.model.House;
import ru.otus.teremapp.repository.ApartmentAccessRepository;
import ru.otus.teremapp.repository.ApartmentRepository;
import ru.otus.teremapp.repository.HouseRepository;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class AccessServiceImplTest {

    private static final long OWNER_ID = 10L;
    private static final long MANAGER_ID = 20L;
    private static final long STRANGER_ID = 99L;
    private static final long TENANT_ID = 30L;
    private static final long HOUSE_ID = 1L;
    private static final long APARTMENT_ID = 5L;

    @Mock
    private ApartmentRepository apartmentRepository;

    @Mock
    private HouseRepository houseRepository;

    @Mock
    private ApartmentAccessRepository apartmentAccessRepository;

    @InjectMocks
    private AccessServiceImpl accessService;

    @Test
    void tenantWithActiveAccessCanViewButNotEditApartment() {
        when(apartmentRepository.findById(APARTMENT_ID))
                .thenReturn(Optional.of(new Apartment(APARTMENT_ID, 1, HOUSE_ID, OWNER_ID)));
        when(apartmentAccessRepository.hasActiveAccess(APARTMENT_ID, TENANT_ID)).thenReturn(true);

        assertThat(accessService.canViewApartment(TENANT_ID, APARTMENT_ID)).isTrue();
        assertThat(accessService.canEditApartment(TENANT_ID, APARTMENT_ID)).isFalse();
    }

    @Test
    void tenantCanSeeHouseConnection() {
        Connection houseConnection = new Connection(3L, "Water", HOUSE_ID, null, 1L);
        when(houseRepository.findById(HOUSE_ID))
                .thenReturn(Optional.of(new House(HOUSE_ID, "Main st, 1", MANAGER_ID)));
        when(apartmentRepository.existsByHouseIdAndOwnerId(HOUSE_ID, TENANT_ID)).thenReturn(false);
        when(apartmentAccessRepository.isTenantInHouse(HOUSE_ID, TENANT_ID)).thenReturn(true);

        assertThat(accessService.canSeeConnection(TENANT_ID, houseConnection)).isTrue();
    }

    @Test
    void tenantCanSeeApartmentConnection() {
        Connection connection = new Connection(3L, "Internet", null, APARTMENT_ID, 1L);
        when(apartmentRepository.findById(APARTMENT_ID))
                .thenReturn(Optional.of(new Apartment(APARTMENT_ID, 1, HOUSE_ID, OWNER_ID)));
        when(apartmentAccessRepository.hasActiveAccess(APARTMENT_ID, TENANT_ID)).thenReturn(true);

        assertThat(accessService.canSeeConnection(TENANT_ID, connection)).isTrue();
        assertThat(accessService.canEditConnection(TENANT_ID, connection)).isFalse();
    }

    @Test
    void ownerCanViewOwnApartment() {
        when(apartmentRepository.findById(APARTMENT_ID))
                .thenReturn(Optional.of(new Apartment(APARTMENT_ID, 1, HOUSE_ID, OWNER_ID)));

        assertThat(accessService.canViewApartment(OWNER_ID, APARTMENT_ID)).isTrue();
    }

    @Test
    void otherUserCannotViewApartment() {
        when(apartmentRepository.findById(APARTMENT_ID))
                .thenReturn(Optional.of(new Apartment(APARTMENT_ID, 1, HOUSE_ID, OWNER_ID)));

        assertThat(accessService.canViewApartment(STRANGER_ID, APARTMENT_ID)).isFalse();
    }

    @Test
    void houseManagerCannotViewApartmentTheyDoNotOwn() {
        when(apartmentRepository.findById(APARTMENT_ID))
                .thenReturn(Optional.of(new Apartment(APARTMENT_ID, 1, HOUSE_ID, OWNER_ID)));

        assertThat(accessService.canViewApartment(MANAGER_ID, APARTMENT_ID)).isFalse();
    }

    @Test
    void missingApartmentIsNotViewable() {
        when(apartmentRepository.findById(APARTMENT_ID)).thenReturn(Optional.empty());

        assertThat(accessService.canViewApartment(OWNER_ID, APARTMENT_ID)).isFalse();
    }

    @Test
    void managerCanViewManagedHouse() {
        when(houseRepository.findById(HOUSE_ID))
                .thenReturn(Optional.of(new House(HOUSE_ID, "Main st, 1", MANAGER_ID)));

        assertThat(accessService.canViewHouse(MANAGER_ID, HOUSE_ID)).isTrue();
    }

    @Test
    void otherUserCannotViewHouse() {
        when(houseRepository.findById(HOUSE_ID))
                .thenReturn(Optional.of(new House(HOUSE_ID, "Main st, 1", MANAGER_ID)));

        assertThat(accessService.canViewHouse(OWNER_ID, HOUSE_ID)).isFalse();
    }

    @Test
    void missingHouseIsNotViewable() {
        when(houseRepository.findById(HOUSE_ID)).thenReturn(Optional.empty());

        assertThat(accessService.canViewHouse(MANAGER_ID, HOUSE_ID)).isFalse();
    }

    @Test
    void apartmentOwnerCannotEditSomeoneElsesApartmentConnection() {
        when(apartmentRepository.findById(APARTMENT_ID))
                .thenReturn(Optional.of(new Apartment(APARTMENT_ID, 1, HOUSE_ID, OWNER_ID)));

        Connection connection = new Connection(3L, "Internet", null, APARTMENT_ID, 1L);
        assertThat(accessService.canEditConnection(STRANGER_ID, connection)).isFalse();
    }

    @Test
    void apartmentOwnerCanEditOwnApartmentConnection() {
        when(apartmentRepository.findById(APARTMENT_ID))
                .thenReturn(Optional.of(new Apartment(APARTMENT_ID, 1, HOUSE_ID, OWNER_ID)));

        Connection connection = new Connection(3L, "Internet", null, APARTMENT_ID, 1L);
        assertThat(accessService.canEditConnection(OWNER_ID, connection)).isTrue();
    }

    @Test
    void houseManagerCanEditHouseConnection() {
        when(houseRepository.findById(HOUSE_ID))
                .thenReturn(Optional.of(new House(HOUSE_ID, "Main st, 1", MANAGER_ID)));

        Connection connection = new Connection(3L, "Water", HOUSE_ID, null, 1L);
        assertThat(accessService.canEditConnection(MANAGER_ID, connection)).isTrue();
    }

    @Test
    void apartmentOwnerCanSeeButCannotEditHouseConnection() {
        Connection houseConnection = new Connection(3L, "Water", HOUSE_ID, null, 1L);
        when(houseRepository.findById(HOUSE_ID))
                .thenReturn(Optional.of(new House(HOUSE_ID, "Main st, 1", MANAGER_ID)));
        when(apartmentRepository.existsByHouseIdAndOwnerId(HOUSE_ID, OWNER_ID)).thenReturn(true);

        assertThat(accessService.canSeeConnection(OWNER_ID, houseConnection)).isTrue();
        assertThat(accessService.canEditConnection(OWNER_ID, houseConnection)).isFalse();
    }
}
