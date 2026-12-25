package ru.otus.teremapp.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.otus.teremapp.dto.ConnectionRequest;
import ru.otus.teremapp.dto.ConnectionResponse;
import ru.otus.teremapp.service.ConnectionService;

import java.util.List;

@RestController
@RequestMapping("/apartments")
public class ApartmentController {

    private final ConnectionService connectionService;

    public ApartmentController(ConnectionService connectionService) {
        this.connectionService = connectionService;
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
}
