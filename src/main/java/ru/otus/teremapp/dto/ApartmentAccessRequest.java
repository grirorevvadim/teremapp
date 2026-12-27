package ru.otus.teremapp.dto;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;

public record ApartmentAccessRequest(@NotBlank @Email String email, @Min(30) @Max(365) Integer days) {
}
