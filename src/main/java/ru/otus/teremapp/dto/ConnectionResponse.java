package ru.otus.teremapp.dto;

public record ConnectionResponse(
        Long id,
        String serviceName,
        String providerName,
        String providerPhone,
        String providerEmail,
        ConnectionLevel level) {
}
