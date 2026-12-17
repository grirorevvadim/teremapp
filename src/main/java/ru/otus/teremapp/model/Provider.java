package ru.otus.teremapp.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("providers")
public record Provider(
        @Id Long id,
        String providerName,
        String providerPhone,
        String providerEmail
) {
}
