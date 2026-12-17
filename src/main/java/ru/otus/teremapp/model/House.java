package ru.otus.teremapp.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("houses")
public record House(
        @Id Long id,
        String address,
        Long managerId
) {
}
