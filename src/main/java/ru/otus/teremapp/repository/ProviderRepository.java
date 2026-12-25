package ru.otus.teremapp.repository;

import org.springframework.data.repository.ListCrudRepository;
import ru.otus.teremapp.model.Provider;

public interface ProviderRepository extends ListCrudRepository<Provider, Long> {
}
