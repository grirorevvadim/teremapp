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
@RequestMapping("/houses")
public class HouseController {

    private final ConnectionService connectionService;

    public HouseController(ConnectionService connectionService) {
        this.connectionService = connectionService;
    }

    @GetMapping("/{houseId}/connections")
    public List<ConnectionView> getConnections(@PathVariable Long houseId, @AuthenticationPrincipal Long userId) {
        return connectionService.getForHouse(userId, houseId);
    }
}
