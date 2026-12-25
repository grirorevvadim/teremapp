package ru.otus.teremapp.service;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import ru.otus.teremapp.dto.ProviderView;
import ru.otus.teremapp.model.Provider;
import ru.otus.teremapp.repository.ProviderRepository;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ProviderServiceImplTest {

    @Mock
    private ProviderRepository providerRepository;

    @InjectMocks
    private ProviderServiceImpl providerService;

    @Test
    void mapsProvidersToViews() {
        when(providerRepository.findAll()).thenReturn(List.of(
                new Provider(1L, "Vodokanal", "+7 000", "vodokanal@test"),
                new Provider(2L, "Inet", "+7 111", "inet@test")));

        assertThat(providerService.getProviders()).containsExactly(
                new ProviderView(1L, "Vodokanal", "+7 000", "vodokanal@test"),
                new ProviderView(2L, "Inet", "+7 111", "inet@test"));
    }

    @Test
    void returnsEmptyListWhenNoProvidersExist() {
        when(providerRepository.findAll()).thenReturn(List.of());

        assertThat(providerService.getProviders()).isEmpty();
    }
}
