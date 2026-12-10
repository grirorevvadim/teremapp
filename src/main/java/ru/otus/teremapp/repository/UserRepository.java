package ru.otus.teremapp.repository;

import org.springframework.data.repository.ListCrudRepository;
import ru.otus.teremapp.model.User;

import java.util.Optional;

public interface UserRepository extends ListCrudRepository<User, Long> {
    Optional<User> findByEmail(String email);
}
