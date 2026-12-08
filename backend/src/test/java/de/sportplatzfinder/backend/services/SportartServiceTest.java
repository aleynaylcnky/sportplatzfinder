package de.sportplatzfinder.backend.services;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;
import org.springframework.test.util.ReflectionTestUtils;

import de.sportplatzfinder.backend.model.Sportart;
import de.sportplatzfinder.backend.repository.SportartRepository;
import de.sportplatzfinder.backend.services.SportartService.SportartAntwort;

@ExtendWith(MockitoExtension.class)
class SportartServiceTest {

    @Mock
    private SportartRepository sportartRepository;

    @InjectMocks
    private SportartService sportartService;

    private static Sportart sportart(long id, String bezeichnung) {
        Sportart sportart = new Sportart(bezeichnung);
        ReflectionTestUtils.setField(sportart, "id", id);
        return sportart;
    }

    @Test
    void alleLadenGibtSportartenAlphabetischSortiertZurueck() {
        when(sportartRepository.findAll(Sort.by("bezeichnung")))
                .thenReturn(List.of(sportart(2, "Basketball"), sportart(1, "Fußball")));

        List<SportartAntwort> ergebnis = sportartService.alleLaden();

        assertThat(ergebnis).containsExactly(
                new SportartAntwort(2, "Basketball"),
                new SportartAntwort(1, "Fußball"));
    }

    @Test
    void alleLadenGibtLeereListeZurueckWennKeineSportartenExistieren() {
        when(sportartRepository.findAll(Sort.by("bezeichnung"))).thenReturn(List.of());

        assertThat(sportartService.alleLaden()).isEmpty();
    }

}
