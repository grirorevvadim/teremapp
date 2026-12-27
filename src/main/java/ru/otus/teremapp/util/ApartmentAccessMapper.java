package ru.otus.teremapp.util;

import ru.otus.teremapp.dto.ApartmentAccessResponse;
import ru.otus.teremapp.model.ApartmentAccess;
import ru.otus.teremapp.model.User;

public class ApartmentAccessMapper {
    public static ApartmentAccessResponse toResponse(ApartmentAccess model, User user) {
        return new ApartmentAccessResponse(user.id(), user.fullName(), user.email(),
                model.grantedAt(), model.expiresAt());
    }
}
