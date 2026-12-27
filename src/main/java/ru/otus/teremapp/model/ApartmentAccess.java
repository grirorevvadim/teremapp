package ru.otus.teremapp.model;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

import java.time.Instant;

@Table("apartment_access")
public record ApartmentAccess(@Id Long id, Long apartmentId, Long userId,
                              Long grantedBy, Instant grantedAt, Instant expiresAt) {
}
