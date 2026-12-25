package ru.otus.teremapp.service;

import ru.otus.teremapp.dto.ProviderView;

import java.util.List;

public interface ProviderService {
    List<ProviderView> getProviders();
}
