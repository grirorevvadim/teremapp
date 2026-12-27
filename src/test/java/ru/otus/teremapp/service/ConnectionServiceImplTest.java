package ru.otus.teremapp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.context.ApplicationEventPublisher;
import ru.otus.teremapp.dto.*;
import ru.otus.teremapp.exception.BadRequestException;
import ru.otus.teremapp.exception.ConflictException;
import ru.otus.teremapp.exception.ForbiddenException;
import ru.otus.teremapp.exception.NotFoundException;
import ru.otus.teremapp.model.Connection;
import ru.otus.teremapp.model.Provider;
import ru.otus.teremapp.repository.ConnectionRepository;
import ru.otus.teremapp.repository.ProviderRepository;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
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

    @Mock
    private ProviderRepository providerRepository;

    @Mock
    ApplicationEventPublisher publisher;

    @InjectMocks
    private ConnectionServiceImpl connectionService;

    @Test
    void returnsApartmentAndHouseConnectionsWhenAccessGranted() {
        List<ConnectionResponse> expected = List.of(
                new ConnectionResponse(1L, "Water", "Vodokanal", "+7 000", "water@test", ConnectionLevel.HOUSE),
                new ConnectionResponse(2L, "Internet", "Inet", null, null, ConnectionLevel.APARTMENT));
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
        List<ConnectionResponse> expected = List.of(
                new ConnectionResponse(1L, "Water", "Vodokanal", "+7 000", "water@test", ConnectionLevel.HOUSE));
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

    @Test
    void createsApartmentConnectionWhenOwnerAndProviderExist() {
        Provider provider = new Provider(7L, "Inet", "+7 111", "inet@test");
        Connection saved = new Connection(33L, "Internet", null, APARTMENT_ID, 7L);
        when(accessService.canEditApartment(USER_ID, APARTMENT_ID)).thenReturn(true);
        when(accessService.canViewApartment(USER_ID, APARTMENT_ID)).thenReturn(true);
        when(providerRepository.findById(7L)).thenReturn(Optional.of(provider));
        when(connectionRepository.existsByApartmentIdAndServiceName(APARTMENT_ID, "Internet")).thenReturn(false);
        when(connectionRepository.save(new Connection(null, "Internet", null, APARTMENT_ID, 7L))).thenReturn(saved);

        ConnectionResponse response = connectionService.createForApartment(
                USER_ID, APARTMENT_ID, new ConnectionRequest("Internet", 7L));

        assertThat(response).isEqualTo(
                new ConnectionResponse(33L, "Internet", "Inet", "+7 111", "inet@test", ConnectionLevel.APARTMENT));
    }

    @Test
    void hidesApartmentWhenUserCannotCreateConnection() {

        assertThatThrownBy(() -> connectionService.createForApartment(
                USER_ID, APARTMENT_ID, new ConnectionRequest("Internet", 7L)))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Apartment not found");
        verifyNoInteractions(providerRepository, connectionRepository);
    }

    @Test
    void rejectsUnknownProvider() {
        when(accessService.canEditApartment(USER_ID, APARTMENT_ID)).thenReturn(true);
        when(accessService.canViewApartment(USER_ID, APARTMENT_ID)).thenReturn(true);
        when(providerRepository.findById(7L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> connectionService.createForApartment(
                USER_ID, APARTMENT_ID, new ConnectionRequest("Internet", 7L)))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("Provider not found");
        verify(connectionRepository, never()).save(org.mockito.ArgumentMatchers.any(Connection.class));
    }

    @Test
    void rejectsDuplicateApartmentConnection() {
        Provider provider = new Provider(7L, "Inet", "+7 111", "inet@test");
        when(accessService.canEditApartment(USER_ID, APARTMENT_ID)).thenReturn(true);
        when(accessService.canViewApartment(USER_ID, APARTMENT_ID)).thenReturn(true);
        when(providerRepository.findById(7L)).thenReturn(Optional.of(provider));
        when(connectionRepository.existsByApartmentIdAndServiceName(APARTMENT_ID, "Internet")).thenReturn(true);

        assertThatThrownBy(() -> connectionService.createForApartment(
                USER_ID, APARTMENT_ID, new ConnectionRequest("Internet", 7L)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Connection already exists");
        verify(connectionRepository, never()).save(org.mockito.ArgumentMatchers.any(Connection.class));
    }

    @Test
    void createsHouseConnectionWhenManagerAndProviderExist() {
        Provider provider = new Provider(7L, "Vodokanal", "+7 222", "water@test");
        Connection saved = new Connection(44L, "Water", HOUSE_ID, null, 7L);
        when(accessService.canEditHouse(USER_ID, HOUSE_ID)).thenReturn(true);
        when(providerRepository.findById(7L)).thenReturn(Optional.of(provider));
        when(connectionRepository.existsByHouseIdAndServiceName(HOUSE_ID, "Water")).thenReturn(false);
        when(connectionRepository.save(new Connection(null, "Water", HOUSE_ID, null, 7L))).thenReturn(saved);

        ConnectionResponse response = connectionService.createForHouse(
                USER_ID, HOUSE_ID, new ConnectionRequest("Water", 7L));

        assertThat(response).isEqualTo(
                new ConnectionResponse(44L, "Water", "Vodokanal", "+7 222", "water@test", ConnectionLevel.HOUSE));
    }

    @Test
    void updatesConnectionWhenUserCanEditIt() {
        Provider provider = new Provider(8L, "New provider", "+7 333", "new@test");
        Connection old = new Connection(33L, "Internet", null, APARTMENT_ID, 7L);
        Connection updated = new Connection(33L, "Fiber", null, APARTMENT_ID, 8L);
        when(connectionRepository.findById(33L)).thenReturn(Optional.of(old));
        when(accessService.canSeeConnection(USER_ID, old)).thenReturn(true);
        when(accessService.canEditConnection(USER_ID, old)).thenReturn(true);
        when(connectionRepository.existsByApartmentIdAndServiceName(APARTMENT_ID, "Fiber")).thenReturn(false);
        when(providerRepository.findById(8L)).thenReturn(Optional.of(provider));
        when(connectionRepository.save(updated)).thenReturn(updated);

        assertThat(connectionService.update(
                USER_ID, 33L, new ConnectionRequest("Fiber", 8L)))
                .isEqualTo(new ConnectionResponse(33L, "Fiber", "New provider", "+7 333", "new@test", ConnectionLevel.APARTMENT));
    }

    @Test
    void rejectsUpdateWhenNewNameAlreadyExistsInScope() {
        Connection old = new Connection(33L, "Internet", null, APARTMENT_ID, 7L);
        when(connectionRepository.findById(33L)).thenReturn(Optional.of(old));
        when(accessService.canSeeConnection(USER_ID, old)).thenReturn(true);
        when(accessService.canEditConnection(USER_ID, old)).thenReturn(true);
        when(connectionRepository.existsByApartmentIdAndServiceName(APARTMENT_ID, "Fiber")).thenReturn(true);

        assertThatThrownBy(() -> connectionService.update(
                USER_ID, 33L, new ConnectionRequest("Fiber", 8L)))
                .isInstanceOf(ConflictException.class)
                .hasMessage("Connection already exists");
        verifyNoInteractions(providerRepository);
    }

    @Test
    void rejectsUpdateWhenConnectionIsHidden() {
        Connection old = new Connection(33L, "Internet", null, APARTMENT_ID, 7L);
        when(connectionRepository.findById(33L)).thenReturn(Optional.of(old));
        when(accessService.canSeeConnection(USER_ID, old)).thenReturn(false);

        assertThatThrownBy(() -> connectionService.update(
                USER_ID, 33L, new ConnectionRequest("Fiber", 8L)))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Connection wasn't found");
        verifyNoInteractions(providerRepository);
    }

    @Test
    void rejectsUpdateWhenUserCannotEditConnection() {
        Connection old = new Connection(33L, "Internet", null, APARTMENT_ID, 7L);
        when(connectionRepository.findById(33L)).thenReturn(Optional.of(old));
        when(accessService.canSeeConnection(USER_ID, old)).thenReturn(true);
        when(accessService.canEditConnection(USER_ID, old)).thenReturn(false);

        assertThatThrownBy(() -> connectionService.update(
                USER_ID, 33L, new ConnectionRequest("Fiber", 8L)))
                .isInstanceOf(ForbiddenException.class)
                .hasMessage("User doesn't have access to edit this connection");
        verifyNoInteractions(providerRepository);
    }

    @Test
    void deletesConnectionWhenUserCanEditIt() {
        Connection connection = new Connection(33L, "Internet", null, APARTMENT_ID, 7L);
        when(connectionRepository.findById(33L)).thenReturn(Optional.of(connection));
        when(accessService.canSeeConnection(USER_ID, connection)).thenReturn(true);
        when(accessService.canEditConnection(USER_ID, connection)).thenReturn(true);

        connectionService.delete(USER_ID, 33L);

        verify(connectionRepository).delete(connection);
    }

    @Test
    void unknownConnectionCannotBeDeleted() {
        when(connectionRepository.findById(33L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> connectionService.delete(USER_ID, 33L))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Connection wasn't found");
        verify(connectionRepository, never()).delete(org.mockito.ArgumentMatchers.any(Connection.class));
    }

    @Test
    void create_publishesCreateEvent() {
        Provider provider = new Provider(7L, "Inet", "+7 111", "inet@test");
        Connection saved = new Connection(33L, "Internet", null, APARTMENT_ID, 7L);
        when(accessService.canEditApartment(USER_ID, APARTMENT_ID)).thenReturn(true);
        when(accessService.canViewApartment(USER_ID, APARTMENT_ID)).thenReturn(true);
        when(providerRepository.findById(7L)).thenReturn(Optional.of(provider));
        when(connectionRepository.existsByApartmentIdAndServiceName(APARTMENT_ID, "Internet")).thenReturn(false);
        when(connectionRepository.save(new Connection(null, "Internet", null, APARTMENT_ID, 7L))).thenReturn(saved);

        // given: права есть, провайдер найден, дубля нет, save возвращает запись
        connectionService.createForApartment(USER_ID, APARTMENT_ID, new ConnectionRequest("Internet", 7L));

        ArgumentCaptor<ConnectionChangedEvent> captor = ArgumentCaptor.forClass(ConnectionChangedEvent.class);
        verify(publisher).publishEvent(captor.capture());
        assertThat(captor.getValue().eventAction()).isEqualTo(EventAction.CREATE);
        assertThat(captor.getValue().actorId()).isEqualTo(USER_ID);
    }

    @Test
    void create_withoutRights_publishesNothing() {
        // given: canViewApartment = false
        assertThatThrownBy(() -> connectionService.createForApartment(USER_ID, APARTMENT_ID, new ConnectionRequest("Fiber", 8L)))
                .isInstanceOf(NotFoundException.class);
        verifyNoInteractions(publisher);
    }
}
