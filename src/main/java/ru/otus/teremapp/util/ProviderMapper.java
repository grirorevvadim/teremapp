package ru.otus.teremapp.util;

import ru.otus.teremapp.dto.ProviderView;
import ru.otus.teremapp.model.Provider;

public class ProviderMapper {
    public static ProviderView mapToView(Provider provider) {
        return new ProviderView(provider.id(), provider.name(), provider.phone(), provider.email());
    }
}
