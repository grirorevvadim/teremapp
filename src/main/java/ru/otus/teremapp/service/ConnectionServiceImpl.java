package ru.otus.teremapp.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import ru.otus.teremapp.dto.EventAction;
import ru.otus.teremapp.dto.ConnectionChangedEvent;
import ru.otus.teremapp.dto.ConnectionRequest;
import ru.otus.teremapp.dto.ConnectionResponse;
import ru.otus.teremapp.exception.BadRequestException;
import ru.otus.teremapp.exception.ConflictException;
import ru.otus.teremapp.exception.ForbiddenException;
import ru.otus.teremapp.exception.NotFoundException;
import ru.otus.teremapp.model.Connection;
import ru.otus.teremapp.model.Provider;
import ru.otus.teremapp.repository.ConnectionRepository;
import ru.otus.teremapp.repository.ProviderRepository;
import ru.otus.teremapp.util.ConnectionMapper;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Slf4j
@Service
public class ConnectionServiceImpl implements ConnectionService {
    private final AccessService access;
    private final ConnectionRepository connectionRepository;
    private final ProviderRepository providerRepository;
    private final ApplicationEventPublisher publisher;

    public ConnectionServiceImpl(AccessService access, ConnectionRepository connections, ProviderRepository provider, ApplicationEventPublisher publisher) {
        this.access = access;
        this.connectionRepository = connections;
        this.providerRepository = provider;
        this.publisher = publisher;
    }

    public List<ConnectionResponse> getForApartment(Long userId, Long apartmentId) {
        if (!access.canViewApartment(userId, apartmentId)) {
            throw new NotFoundException("Apartment not found");
        }
        return connectionRepository.findByApartmentWithHouse(apartmentId);
    }

    public List<ConnectionResponse> getForHouse(Long userId, Long houseId) {
        if (!access.canViewHouse(userId, houseId)) {
            throw new NotFoundException("House not found");
        }
        return connectionRepository.findByHouse(houseId);
    }

    private void checkConnection(Long userId, Connection connectionById) {
        if (!access.canSeeConnection(userId, connectionById)) {
            log.warn("Connection wasn't found");
            throw new NotFoundException("Connection wasn't found");
        }
        if (!access.canEditConnection(userId, connectionById)) {
            log.warn("User doesn't have access to edit this connection");
            throw new ForbiddenException("User doesn't have access to edit this connection");
        }
    }

    @Override
    @Transactional
    public ConnectionResponse createForApartment(Long userId, Long apartmentId, ConnectionRequest req) {
        if (!access.canViewApartment(userId, apartmentId)) {
            throw new NotFoundException("Apartment not found");
        }
        if (!access.canEditApartment(userId, apartmentId)) {
            throw new ForbiddenException("User doesn't have right to edit this apartment");
        }
        Provider provider = findProvider(req.providerId());
        if (connectionRepository.existsByApartmentIdAndServiceName(apartmentId, req.serviceName())) {
            throw new ConflictException("Connection already exists");
        }
        Connection saved = connectionRepository.save(
                new Connection(null, req.serviceName(), null, apartmentId, provider.id()));
        createEvent(userId, saved, EventAction.CREATE);
        return ConnectionMapper.toResponse(saved, provider);
    }

    private void createEvent(Long userId, Connection saved, EventAction eventAction) {
        publisher.publishEvent(new ConnectionChangedEvent(
                UUID.randomUUID(), Instant.now(), userId, eventAction,
                saved.id(), saved.serviceName(), saved.houseId(), saved.apartmentId()));
    }

    @Override
    @Transactional
    public ConnectionResponse createForHouse(Long userId, Long houseId, ConnectionRequest req) {
        if (!access.canEditHouse(userId, houseId)) {
            throw new NotFoundException("House not found");
        }
        Provider provider = findProvider(req.providerId());
        Connection createdConnection;
        boolean isExistingConnection = connectionRepository.existsByHouseIdAndServiceName(houseId, req.serviceName());
        if (isExistingConnection)
            throw new ConflictException("Connection already exists");
        else {
            createdConnection = connectionRepository.save(new Connection(null, req.serviceName(), houseId, null, provider.id()));
            createEvent(userId, createdConnection, EventAction.CREATE);
        }
        return ConnectionMapper.toResponse(createdConnection, provider);
    }

    private Provider findProvider(Long id) {
        Optional<Provider> provider = providerRepository.findById(id);
        if (provider.isEmpty()) throw new BadRequestException("Provider not found");
        return provider.get();
    }

    private boolean existsInScope(Connection c, String name) {
        return c.houseId() != null
                ? connectionRepository.existsByHouseIdAndServiceName(c.houseId(), name)
                : connectionRepository.existsByApartmentIdAndServiceName(c.apartmentId(), name);
    }

    @Override
    @Transactional
    public ConnectionResponse update(Long userId, Long connectionId, ConnectionRequest req) {
        Optional<Connection> connectionById = connectionRepository.findById(connectionId);
        if (connectionById.isPresent()) checkConnection(userId, connectionById.get());
        else throw new NotFoundException("Connection wasn't found");

        Connection old = connectionById.get();
        if (!old.serviceName().equals(req.serviceName()) && existsInScope(old, req.serviceName())) {
            throw new ConflictException("Connection already exists");
        }

        Provider provider = findProvider(req.providerId());
        Connection save = connectionRepository.save(new Connection(connectionById.get().id(),
                req.serviceName(),
                connectionById.get().houseId(),
                connectionById.get().apartmentId(),
                provider.id()));
        createEvent(userId, save, EventAction.UPDATE);
        return ConnectionMapper.toResponse(save, provider);
    }

    @Override
    @Transactional
    public void delete(Long userId, Long connectionId) {
        Optional<Connection> connectionById = connectionRepository.findById(connectionId);
        if (connectionById.isPresent())
            checkConnection(userId, connectionById.get());
        else throw new NotFoundException("Connection wasn't found");
        connectionRepository.delete(connectionById.get());
        createEvent(userId, connectionById.get(), EventAction.DELETE);
    }
}
