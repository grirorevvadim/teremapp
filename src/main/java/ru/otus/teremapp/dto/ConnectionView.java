package ru.otus.teremapp.dto;

public record ConnectionView(
        Long id,
        String serviceName,
        String providerName,
        String level      // 'HOUSE' или 'APARTMENT'
) {}