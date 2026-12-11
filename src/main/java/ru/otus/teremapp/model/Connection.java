package ru.otus.teremapp.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("connections")
public record Connection(
        @Id Long id,
        String serviceName,
        Long houseId,
        Long apartmentId,
        Long providerId

) {
}
