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

import de.sportplatzfinder.backend.model.Sport;
import de.sportplatzfinder.backend.repository.SportRepository;
import de.sportplatzfinder.backend.services.SportService.SportResponse;

@ExtendWith(MockitoExtension.class)
class SportServiceTest {

    @Mock
    private SportRepository sportRepository;

    @InjectMocks
    private SportService sportService;

    private static Sport sport(long id, String name) {
        Sport sport = new Sport(name);
        ReflectionTestUtils.setField(sport, "id", id);
        return sport;
    }

    @Test
    void findAllReturnsSportsSortedAlphabetically() {
        when(sportRepository.findAll(Sort.by("name")))
                .thenReturn(List.of(sport(2, "Basketball"), sport(1, "Fußball")));

        List<SportResponse> result = sportService.findAll();

        assertThat(result).containsExactly(
                new SportResponse(2, "Basketball"),
                new SportResponse(1, "Fußball"));
    }

    @Test
    void findAllReturnsEmptyListWhenNoSportsExist() {
        when(sportRepository.findAll(Sort.by("name"))).thenReturn(List.of());

        assertThat(sportService.findAll()).isEmpty();
    }

}
