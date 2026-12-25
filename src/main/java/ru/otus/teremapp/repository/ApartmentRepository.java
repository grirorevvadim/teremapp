package ru.otus.teremapp.repository;

import org.springframework.data.repository.ListCrudRepository;
import ru.otus.teremapp.model.Apartment;

public interface ApartmentRepository extends ListCrudRepository<Apartment, Long> {
    boolean existsByHouseIdAndOwnerId(Long houseId, Long ownerId);
}
