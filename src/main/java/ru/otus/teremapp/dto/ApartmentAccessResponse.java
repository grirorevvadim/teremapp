package ru.otus.teremapp.dto;

import java.time.Instant;

public record ApartmentAccessResponse(Long userId,
                                      String fullName,
                                      String email,
                                      Instant grantedAt,
                                      Instant expiresAt) {
}
