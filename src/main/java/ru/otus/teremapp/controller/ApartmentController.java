package ru.otus.teremapp.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.otus.teremapp.dto.ApartmentAccessRequest;
import ru.otus.teremapp.dto.ApartmentAccessResponse;
import ru.otus.teremapp.dto.ConnectionRequest;
import ru.otus.teremapp.dto.ConnectionResponse;
import ru.otus.teremapp.service.ApartmentAccessService;
import ru.otus.teremapp.service.ConnectionService;

import java.util.List;

@RestController
@RequestMapping("/apartments")
public class ApartmentController {

    private final ConnectionService connectionService;

    private final ApartmentAccessService apartmentAccessService;

    public ApartmentController(ConnectionService connectionService, ApartmentAccessService accessService) {
        this.connectionService = connectionService;
        this.apartmentAccessService = accessService;
    }

    @GetMapping("/{apartmentId}/connections")
    public List<ConnectionResponse> getConnections(@PathVariable Long apartmentId, @AuthenticationPrincipal Long userId) {
        return connectionService.getForApartment(userId, apartmentId);
    }

    @PostMapping("/{apartmentId}/connections")
    @ResponseStatus(HttpStatus.CREATED)
    public ConnectionResponse addConnection(@PathVariable Long apartmentId, @AuthenticationPrincipal Long userId,
                                            @Valid @RequestBody ConnectionRequest connectionRequest) {
        return connectionService.createForApartment(userId, apartmentId, connectionRequest);
    }

    @GetMapping("/{apartmentId}/tenants")
    public List<ApartmentAccessResponse> getTenants(@PathVariable Long apartmentId, @AuthenticationPrincipal Long userId) {
        return apartmentAccessService.getTenants(userId, apartmentId);
    }

    @PostMapping("/{apartmentId}/tenants")
    @ResponseStatus(HttpStatus.CREATED)
    public ApartmentAccessResponse createTenant(@PathVariable Long apartmentId,
                                                @AuthenticationPrincipal Long userId,
                                                @RequestBody @Valid ApartmentAccessRequest apartmentAccessRequest) {
        return apartmentAccessService.addTenant(userId, apartmentId, apartmentAccessRequest);
    }

    @DeleteMapping("/{apartmentId}/tenants/{tenantId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTenant(@PathVariable Long apartmentId, @PathVariable Long tenantId,
                             @AuthenticationPrincipal Long userId) {
        apartmentAccessService.deleteTenant(userId, apartmentId, tenantId);
    }
}
