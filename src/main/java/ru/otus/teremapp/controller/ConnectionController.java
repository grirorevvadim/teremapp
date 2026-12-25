package ru.otus.teremapp.controller;

import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import ru.otus.teremapp.dto.ConnectionRequest;
import ru.otus.teremapp.dto.ConnectionResponse;
import ru.otus.teremapp.service.ConnectionService;

@RestController
@RequestMapping("/connections")
public class ConnectionController {
    private final ConnectionService connectionService;

    public ConnectionController(ConnectionService connectionService) {
        this.connectionService = connectionService;
    }

    @PutMapping("/{connectionId}")
    public ConnectionResponse updateConnection(@PathVariable Long connectionId, @AuthenticationPrincipal Long userId,
                                               @Valid @RequestBody ConnectionRequest connectionRequest) {
        return connectionService.update(userId, connectionId, connectionRequest);
    }

    @DeleteMapping("/{connectionId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteConnection(@PathVariable Long connectionId, @AuthenticationPrincipal Long userId) {
        connectionService.delete(userId, connectionId);
    }
}
