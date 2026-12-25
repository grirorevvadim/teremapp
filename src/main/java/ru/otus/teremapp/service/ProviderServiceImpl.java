package ru.otus.teremapp.service;

import org.springframework.stereotype.Service;
import ru.otus.teremapp.dto.ProviderView;
import ru.otus.teremapp.model.Provider;
import ru.otus.teremapp.repository.ProviderRepository;
import ru.otus.teremapp.util.ProviderMapper;

import java.util.ArrayList;
import java.util.List;

@Service
public class ProviderServiceImpl implements ProviderService {

    private final ProviderRepository providerRepository;

    public ProviderServiceImpl(ProviderRepository providerRepository) {
        this.providerRepository = providerRepository;
    }

    @Override
    public List<ProviderView> getProviders() {
        List<Provider> all = providerRepository.findAll();
        List<ProviderView> result = new ArrayList<>();
        for (Provider p : all) {
            result.add(ProviderMapper.mapToView(p));
        }
        return result;
    }
}
