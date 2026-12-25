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
@RequestMapping("/houses")
public class HouseController {

    private final ConnectionService connectionService;

    public HouseController(ConnectionService connectionService) {
        this.connectionService = connectionService;
    }

    @GetMapping("/{houseId}/connections")
    public List<ConnectionResponse> getConnections(@PathVariable Long houseId, @AuthenticationPrincipal Long userId) {
        return connectionService.getForHouse(userId, houseId);
    }

    @PostMapping("/{houseId}/connections")
    @ResponseStatus(HttpStatus.CREATED)
    public ConnectionResponse addConnection(@PathVariable Long houseId, @AuthenticationPrincipal Long userId,
                                            @Valid @RequestBody ConnectionRequest connectionRequest) {
        return connectionService.createForHouse(userId, houseId, connectionRequest);
    }
}

