package ru.otus.teremapp.service;

import org.springframework.stereotype.Service;
import ru.otus.teremapp.model.Connection;
import ru.otus.teremapp.repository.ApartmentAccessRepository;
import ru.otus.teremapp.repository.ApartmentRepository;
import ru.otus.teremapp.repository.HouseRepository;

@Service
public class AccessServiceImpl implements AccessService {
    private final ApartmentRepository apartmentRepository;
    private final HouseRepository houseRepository;
    private final ApartmentAccessRepository apartmentAccessRepository;

    public AccessServiceImpl(ApartmentRepository apartmentRepository, HouseRepository houseRepository, ApartmentAccessRepository apartmentAccessRepository) {
        this.apartmentRepository = apartmentRepository;
        this.houseRepository = houseRepository;
        this.apartmentAccessRepository = apartmentAccessRepository;
    }

    @Override
    public boolean canViewApartment(Long userId, Long apartmentId) {
        return isOwner(userId, apartmentId) ||
                apartmentAccessRepository.hasActiveAccess(apartmentId, userId);
    }

    private boolean isOwner(Long userId, Long apartmentId) {
        return apartmentRepository.findById(apartmentId)
                .filter(a -> a.ownerId().equals(userId))
                .isPresent();
    }

    @Override
    public boolean canViewHouse(Long userId, Long houseId) {
        return houseRepository.findById(houseId)
                .filter(h -> h.managerId().equals(userId))
                .isPresent();
    }

    @Override
    public boolean canEditApartment(Long userId, Long apartmentId) {
        return isOwner(userId, apartmentId);
    }

    @Override
    public boolean canEditHouse(Long userId, Long houseId) {
        return houseRepository.findById(houseId)
                .filter(h -> h.managerId().equals(userId))
                .isPresent();
    }

    @Override
    public boolean canEditConnection(Long userId, Connection connection) {
        if (connection.houseId() != null) {
            return canEditHouse(userId, connection.houseId());
        }
        return canEditApartment(userId, connection.apartmentId());
    }

    @Override
    public boolean canSeeConnection(Long userId, Connection c) {
        if (c.houseId() != null) {
            return canViewHouse(userId, c.houseId())
                    || apartmentRepository.existsByHouseIdAndOwnerId(c.houseId(), userId)
                    || apartmentAccessRepository.isTenantInHouse(c.houseId(), userId);
        }
        return canViewApartment(userId, c.apartmentId());
    }
}
