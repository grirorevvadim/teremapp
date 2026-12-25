package ru.otus.teremapp.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record ConnectionRequest(@NotBlank @Size(max = 100) String serviceName, @NotNull Long providerId) {
}
