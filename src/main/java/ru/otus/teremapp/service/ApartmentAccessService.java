package ru.otus.teremapp.service;

import ru.otus.teremapp.dto.ApartmentAccessRequest;
import ru.otus.teremapp.dto.ApartmentAccessResponse;

import java.util.List;

public interface ApartmentAccessService {
    ApartmentAccessResponse addTenant(Long userId, Long apartmentId, ApartmentAccessRequest apartmentAccessRequest);

    List<ApartmentAccessResponse> getTenants(Long userId, Long apartmentId);

    void deleteTenant(Long userId, Long apartmentId, Long tenantId);

}
