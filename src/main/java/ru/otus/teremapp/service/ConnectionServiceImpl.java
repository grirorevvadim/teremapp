package ru.otus.teremapp.service;

import org.springframework.stereotype.Service;
import ru.otus.teremapp.dto.ConnectionView;
import ru.otus.teremapp.exception.NotFoundException;
import ru.otus.teremapp.repository.ConnectionRepository;

import java.util.List;

@Service
public class ConnectionServiceImpl implements ConnectionService {
    private final AccessService access;
    private final ConnectionRepository connections;

    public ConnectionServiceImpl(AccessService access, ConnectionRepository connections) {
        this.access = access;
        this.connections = connections;
    }

    public List<ConnectionView> getForApartment(Long userId, Long apartmentId) {
        if (!access.canViewApartment(userId, apartmentId)) {
            throw new NotFoundException("Apartment not found");
        }
        return connections.findByApartmentWithHouse(apartmentId);
    }

    public List<ConnectionView> getForHouse(Long userId, Long houseId) {
        if (!access.canViewHouse(userId, houseId)) {
            throw new NotFoundException("House not found");
        }
        return connections.findByHouse(houseId);
    }
}
