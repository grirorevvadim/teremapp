package ru.otus.teremapp.controller;

import org.springframework.web.bind.annotation.*;
import ru.otus.teremapp.dto.ConnectionView;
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
    public List<ConnectionView> getConnections(@PathVariable Long apartmentId, @RequestHeader("X-User-Id") Long userId) {
        return connectionService.getForApartment(userId, apartmentId);
    }
}
