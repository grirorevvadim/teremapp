package ru.otus.teremapp.dto;

public record ConnectionView(
        Long id,
        String serviceName,
        String providerName,
        ConnectionLevel level      // 'HOUSE' или 'APARTMENT'
) {}