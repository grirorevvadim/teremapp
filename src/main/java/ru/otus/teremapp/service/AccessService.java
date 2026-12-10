package ru.otus.teremapp.service;

public interface AccessService {
    boolean canViewApartment(Long userId, Long apartmentId);

    boolean canViewHouse(Long userId, Long houseId);
}
