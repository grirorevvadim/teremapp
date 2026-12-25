package ru.otus.teremapp.util;

import ru.otus.teremapp.dto.ConnectionResponse;
import ru.otus.teremapp.dto.ConnectionLevel;
import ru.otus.teremapp.model.Connection;
import ru.otus.teremapp.model.Provider;

public class ConnectionMapper {
    public static ConnectionResponse toResponse(Connection connection, Provider provider){
        ConnectionLevel level = connection.houseId() != null ? ConnectionLevel.HOUSE : ConnectionLevel.APARTMENT;
        return new ConnectionResponse(connection.id(), connection.serviceName(), provider.name(), provider.phone(), provider.email(), level);
    }
}
