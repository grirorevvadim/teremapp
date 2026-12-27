package ru.otus.teremapp.service;

import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.otus.teremapp.dto.ApartmentAccessRequest;
import ru.otus.teremapp.dto.ApartmentAccessResponse;
import ru.otus.teremapp.exception.ConflictException;
import ru.otus.teremapp.exception.ForbiddenException;
import ru.otus.teremapp.exception.NotFoundException;
import ru.otus.teremapp.model.ApartmentAccess;
import ru.otus.teremapp.model.User;
import ru.otus.teremapp.repository.ApartmentAccessRepository;
import ru.otus.teremapp.repository.UserRepository;
import ru.otus.teremapp.util.ApartmentAccessMapper;

import java.time.Duration;
import java.time.Instant;
import java.util.List;
import java.util.Optional;

@Service
public class ApartmentAccessServiceImpl implements ApartmentAccessService {
    private final AccessService accessService;
    private final ApartmentAccessRepository apartmentAccessRepository;
    private final UserRepository userRepository;

    public ApartmentAccessServiceImpl(AccessService accessService, ApartmentAccessRepository apartmentAccessRepository, UserRepository userRepository) {
        this.accessService = accessService;
        this.apartmentAccessRepository = apartmentAccessRepository;
        this.userRepository = userRepository;
    }

    @Override
    @Transactional
    public ApartmentAccessResponse addTenant(Long userId, Long apartmentId, ApartmentAccessRequest apartmentAccessRequest) {
        checkUserAccess(userId, apartmentId);
        User tenantUser = userRepository.findByEmail(apartmentAccessRequest.email()).orElseThrow(() ->
                new NotFoundException("Tenant user not found"));
        Optional<ApartmentAccess> byApartmentIdAndUserId = apartmentAccessRepository.findByApartmentIdAndUserId(apartmentId, tenantUser.id());

        Instant now = Instant.now();
        Optional<ApartmentAccess> existing = apartmentAccessRepository.findByApartmentIdAndUserId(apartmentId, tenantUser.id());

        if (existing.isPresent() && byApartmentIdAndUserId.get().expiresAt().isAfter(now)) {
            throw new ConflictException("User with this email already has access to this apartment");
        }
        Long id = existing.map(ApartmentAccess::id).orElse(null);   // null: вставка, иначе update
        ApartmentAccess saved = apartmentAccessRepository.save(new ApartmentAccess(
                id, apartmentId, tenantUser.id(), userId, now, now.plus(Duration.ofDays(apartmentAccessRequest.days()))));
        return ApartmentAccessMapper.toResponse(saved, tenantUser);
    }

    private void checkUserAccess(Long userId, Long apartmentId) {
        if (!accessService.canViewApartment(userId, apartmentId)) throw new NotFoundException("Apartment not found");
        if (!accessService.canEditApartment(userId, apartmentId))
            throw new ForbiddenException("User doesn't have right to update the apartment");
    }

    @Override
    public List<ApartmentAccessResponse> getTenants(Long userId, Long apartmentId) {
        checkUserAccess(userId, apartmentId);
        return apartmentAccessRepository.findTenantViews(apartmentId);
    }

    @Override
    @Transactional
    public void deleteTenant(Long userId, Long apartmentId, Long tenantId) {
        checkUserAccess(userId, apartmentId);
        long amount = apartmentAccessRepository.deleteByApartmentIdAndUserId(apartmentId, tenantId);
        if (amount == 0) throw new NotFoundException("Tenant wasn't found");
    }
}
