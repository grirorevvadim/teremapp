package ru.otus.teremapp.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table
public record Connection(
        @Id Long id,
        String service_name,
        Long houseId,
        Long apartmentId,
        Long providerId

) {
}
