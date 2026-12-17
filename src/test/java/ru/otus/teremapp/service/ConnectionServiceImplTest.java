package ru.otus.teremapp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.otus.teremapp.dto.ConnectionView;
import ru.otus.teremapp.exception.NotFoundException;
import ru.otus.teremapp.repository.ConnectionRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ConnectionServiceImplTest {

    private static final long USER_ID = 10L;
    private static final long HOUSE_ID = 1L;
    private static final long APARTMENT_ID = 5L;

    @Mock
    private AccessService accessService;

    @Mock
    private ConnectionRepository connectionRepository;

    @InjectMocks
    private ConnectionServiceImpl connectionService;

    @Test
    void returnsApartmentAndHouseConnectionsWhenAccessGranted() {
        List<ConnectionView> expected = List.of(
                new ConnectionView(1L, "Water", "Vodokanal", "HOUSE"),
                new ConnectionView(2L, "Internet", "Inet", "APARTMENT"));
        when(accessService.canViewApartment(USER_ID, APARTMENT_ID)).thenReturn(true);
        when(connectionRepository.findByApartmentWithHouse(APARTMENT_ID)).thenReturn(expected);

        assertThat(connectionService.getForApartment(USER_ID, APARTMENT_ID)).isEqualTo(expected);
    }

    @Test
    void hidesApartmentAsNotFoundWhenAccessDenied() {
        when(accessService.canViewApartment(USER_ID, APARTMENT_ID)).thenReturn(false);

        assertThatThrownBy(() -> connectionService.getForApartment(USER_ID, APARTMENT_ID))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Apartment not found");
        verifyNoInteractions(connectionRepository);
    }

    @Test
    void returnsHouseConnectionsWhenAccessGranted() {
        List<ConnectionView> expected = List.of(new ConnectionView(1L, "Water", "Vodokanal", "HOUSE"));
        when(accessService.canViewHouse(USER_ID, HOUSE_ID)).thenReturn(true);
        when(connectionRepository.findByHouse(HOUSE_ID)).thenReturn(expected);

        assertThat(connectionService.getForHouse(USER_ID, HOUSE_ID)).isEqualTo(expected);
    }

    @Test
    void hidesHouseAsNotFoundWhenAccessDenied() {
        when(accessService.canViewHouse(USER_ID, HOUSE_ID)).thenReturn(false);

        assertThatThrownBy(() -> connectionService.getForHouse(USER_ID, HOUSE_ID))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("House not found");
        verifyNoInteractions(connectionRepository);
    }
}
