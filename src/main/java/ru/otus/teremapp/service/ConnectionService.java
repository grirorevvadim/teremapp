package ru.otus.teremapp.service;

import ru.otus.teremapp.dto.ConnectionRequest;
import ru.otus.teremapp.dto.ConnectionResponse;

import java.util.List;

public interface ConnectionService {
    List<ConnectionResponse> getForApartment(Long userId, Long apartmentId);

    List<ConnectionResponse> getForHouse(Long userId, Long houseId);

    ConnectionResponse createForApartment(Long userId, Long apartmentId, ConnectionRequest req);

    ConnectionResponse createForHouse(Long userId, Long houseId, ConnectionRequest req);

    ConnectionResponse update(Long userId, Long connectionId, ConnectionRequest req);

    void delete(Long userId, Long connectionId);
}
