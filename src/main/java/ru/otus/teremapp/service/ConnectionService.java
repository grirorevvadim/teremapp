package ru.otus.teremapp.service;

import ru.otus.teremapp.dto.ConnectionView;

import java.util.List;

public interface ConnectionService {
    List<ConnectionView> getForApartment(Long userId, Long apartmentId);

    List<ConnectionView> getForHouse(Long userId, Long houseId);
}
