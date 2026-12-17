package ru.otus.teremapp.repository;

import org.springframework.data.repository.ListCrudRepository;
import ru.otus.teremapp.model.House;

public interface HouseRepository extends ListCrudRepository<House, Long> {
}
