package ru.otus.teremapp.service;

import ru.otus.teremapp.model.Connection;

public interface AccessService {
    boolean canViewApartment(Long userId, Long apartmentId);

    boolean canViewHouse(Long userId, Long houseId);

    boolean canEditApartment(Long userId, Long apartmentId);

    boolean canEditHouse(Long userId, Long houseId);

    boolean canEditConnection(Long userId, Connection connection);

    boolean canSeeConnection(Long userId, Connection c);
}
