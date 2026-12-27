package ru.otus.teremapp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.otus.teremapp.dto.ApartmentAccessRequest;
import ru.otus.teremapp.dto.ApartmentAccessResponse;
import ru.otus.teremapp.exception.ConflictException;
import ru.otus.teremapp.exception.ForbiddenException;
import ru.otus.teremapp.exception.NotFoundException;
import ru.otus.teremapp.model.ApartmentAccess;
import ru.otus.teremapp.model.Role;
import ru.otus.teremapp.model.User;
import ru.otus.teremapp.repository.ApartmentAccessRepository;
import ru.otus.teremapp.repository.UserRepository;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ApartmentAccessServiceImplTest {

    private static final long OWNER_ID = 10L;
    private static final long TENANT_ID = 30L;
    private static final long APARTMENT_ID = 5L;
    private static final User TENANT = new User(TENANT_ID, "Tom Tenant", "tom@test", "hash", Role.USER);

    @Mock
    private AccessService accessService;

    @Mock
    private ApartmentAccessRepository apartmentAccessRepository;

    @Mock
    private UserRepository userRepository;

    @InjectMocks
    private ApartmentAccessServiceImpl service;

    private void ownerCanEdit() {
        when(accessService.canViewApartment(OWNER_ID, APARTMENT_ID)).thenReturn(true);
        when(accessService.canEditApartment(OWNER_ID, APARTMENT_ID)).thenReturn(true);
    }

    @Test
    void addsNewTenantWithRequestedExpiration() {
        ownerCanEdit();
        when(userRepository.findByEmail("tom@test")).thenReturn(Optional.of(TENANT));
        when(apartmentAccessRepository.findByApartmentIdAndUserId(APARTMENT_ID, TENANT_ID)).thenReturn(Optional.empty());
        when(apartmentAccessRepository.save(any(ApartmentAccess.class))).thenAnswer(i -> i.getArgument(0));

        Instant before = Instant.now();
        ApartmentAccessResponse response = service.addTenant(OWNER_ID, APARTMENT_ID,
                new ApartmentAccessRequest("tom@test", 30));

        ArgumentCaptor<ApartmentAccess> saved = ArgumentCaptor.forClass(ApartmentAccess.class);
        verify(apartmentAccessRepository).save(saved.capture());
        ApartmentAccess access = saved.getValue();
        assertThat(access.id()).isNull();
        assertThat(access.apartmentId()).isEqualTo(APARTMENT_ID);
        assertThat(access.userId()).isEqualTo(TENANT_ID);
        assertThat(access.grantedBy()).isEqualTo(OWNER_ID);
        assertThat(Duration.between(access.grantedAt(), access.expiresAt())).isEqualTo(Duration.ofDays(30));
        assertThat(access.grantedAt()).isAfterOrEqualTo(before);
        assertThat(response.userId()).isEqualTo(TENANT_ID);
        assertThat(response.fullName()).isEqualTo("Tom Tenant");
        assertThat(response.email()).isEqualTo("tom@test");
        assertThat(response.expiresAt()).isEqualTo(access.expiresAt());
    }

    @Test
    void renewsExpiredAccessByUpdatingExistingRow() {
        ownerCanEdit();
        Instant longAgo = Instant.now().minus(Duration.ofDays(100));
        ApartmentAccess expired = new ApartmentAccess(77L, APARTMENT_ID, TENANT_ID, OWNER_ID,
                longAgo, longAgo.plus(Duration.ofDays(30)));
        when(userRepository.findByEmail("tom@test")).thenReturn(Optional.of(TENANT));
        when(apartmentAccessRepository.findByApartmentIdAndUserId(APARTMENT_ID, TENANT_ID))
                .thenReturn(Optional.of(expired));
        when(apartmentAccessRepository.save(any(ApartmentAccess.class))).thenAnswer(i -> i.getArgument(0));

        service.addTenant(OWNER_ID, APARTMENT_ID, new ApartmentAccessRequest("tom@test", 60));

        ArgumentCaptor<ApartmentAccess> saved = ArgumentCaptor.forClass(ApartmentAccess.class);
        verify(apartmentAccessRepository).save(saved.capture());
        assertThat(saved.getValue().id()).isEqualTo(77L);
        assertThat(saved.getValue().expiresAt()).isAfter(Instant.now().plus(Duration.ofDays(59)));
    }

    @Test
    void rejectsTenantWhoseAccessIsStillActive() {
        ownerCanEdit();
        ApartmentAccess active = new ApartmentAccess(77L, APARTMENT_ID, TENANT_ID, OWNER_ID,
                Instant.now(), Instant.now().plus(Duration.ofDays(10)));
        when(userRepository.findByEmail("tom@test")).thenReturn(Optional.of(TENANT));
        when(apartmentAccessRepository.findByApartmentIdAndUserId(APARTMENT_ID, TENANT_ID))
                .thenReturn(Optional.of(active));

        assertThatThrownBy(() -> service.addTenant(OWNER_ID, APARTMENT_ID, new ApartmentAccessRequest("tom@test", 30)))
                .isInstanceOf(ConflictException.class);

        verify(apartmentAccessRepository, never()).save(any());
    }

    @Test
    void rejectsUnknownTenantEmail() {
        ownerCanEdit();
        when(userRepository.findByEmail("nobody@test")).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.addTenant(OWNER_ID, APARTMENT_ID, new ApartmentAccessRequest("nobody@test", 30)))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Tenant user not found");

        verify(apartmentAccessRepository, never()).save(any());
    }

    @Test
    void hidesApartmentFromUserWhoCannotViewIt() {
        when(accessService.canViewApartment(OWNER_ID, APARTMENT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.addTenant(OWNER_ID, APARTMENT_ID, new ApartmentAccessRequest("tom@test", 30)))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.getTenants(OWNER_ID, APARTMENT_ID))
                .isInstanceOf(NotFoundException.class);
        assertThatThrownBy(() -> service.deleteTenant(OWNER_ID, APARTMENT_ID, TENANT_ID))
                .isInstanceOf(NotFoundException.class);

        verifyNoInteractions(apartmentAccessRepository, userRepository);
    }

    @Test
    void forbidsTenantFromManagingTenants() {
        when(accessService.canViewApartment(TENANT_ID, APARTMENT_ID)).thenReturn(true);
        when(accessService.canEditApartment(TENANT_ID, APARTMENT_ID)).thenReturn(false);

        assertThatThrownBy(() -> service.addTenant(TENANT_ID, APARTMENT_ID, new ApartmentAccessRequest("tom@test", 30)))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.getTenants(TENANT_ID, APARTMENT_ID))
                .isInstanceOf(ForbiddenException.class);
        assertThatThrownBy(() -> service.deleteTenant(TENANT_ID, APARTMENT_ID, TENANT_ID))
                .isInstanceOf(ForbiddenException.class);

        verifyNoInteractions(apartmentAccessRepository, userRepository);
    }

    @Test
    void returnsTenantViewsForOwner() {
        ownerCanEdit();
        Instant now = Instant.now();
        List<ApartmentAccessResponse> views = List.of(
                new ApartmentAccessResponse(TENANT_ID, "Tom Tenant", "tom@test", now, now.plusSeconds(60)));
        when(apartmentAccessRepository.findTenantViews(APARTMENT_ID)).thenReturn(views);

        assertThat(service.getTenants(OWNER_ID, APARTMENT_ID)).isEqualTo(views);
    }

    @Test
    void deletesTenant() {
        ownerCanEdit();
        when(apartmentAccessRepository.deleteByApartmentIdAndUserId(APARTMENT_ID, TENANT_ID)).thenReturn(1L);

        service.deleteTenant(OWNER_ID, APARTMENT_ID, TENANT_ID);

        verify(apartmentAccessRepository).deleteByApartmentIdAndUserId(APARTMENT_ID, TENANT_ID);
    }

    @Test
    void failsToDeleteMissingTenant() {
        ownerCanEdit();
        when(apartmentAccessRepository.deleteByApartmentIdAndUserId(APARTMENT_ID, TENANT_ID)).thenReturn(0L);

        assertThatThrownBy(() -> service.deleteTenant(OWNER_ID, APARTMENT_ID, TENANT_ID))
                .isInstanceOf(NotFoundException.class)
                .hasMessage("Tenant wasn't found");
    }
}
