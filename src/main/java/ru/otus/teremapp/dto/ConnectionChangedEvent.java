package ru.otus.teremapp.dto;

import java.time.Instant;
import java.util.UUID;

public record ConnectionChangedEvent(
        UUID eventId,
        Instant occurredAt,
        Long actorId,
        EventAction eventAction,        // CREATE, UPDATE, DELETE
        Long connectionId,
        String serviceName,
        Long houseId,
        Long apartmentId
) {}
