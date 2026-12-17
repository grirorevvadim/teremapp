package ru.otus.teremapp.controller;

import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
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
    public List<ConnectionView> getConnections(@PathVariable Long apartmentId, @AuthenticationPrincipal Long userId) {
        return connectionService.getForApartment(userId, apartmentId);
    }
}
