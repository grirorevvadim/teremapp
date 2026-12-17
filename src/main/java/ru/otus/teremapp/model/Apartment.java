package ru.otus.teremapp.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("apartments")
public record Apartment(
        @Id Long id,
        int number,
        Long houseId,
        Long ownerId
) {
}
