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
import de.sportplatzfinder.backend.services.SportTypeService.SportTypeResponse;

@ExtendWith(MockitoExtension.class)
class SportTypeServiceTest {

    @Mock
    private SportartRepository sportTypeRepository;

    @InjectMocks
    private SportTypeService sportTypeService;

    private static Sportart sportType(long id, String name) {
        Sportart sportType = new Sportart(name);
        ReflectionTestUtils.setField(sportType, "id", id);
        return sportType;
    }

    @Test
    void findAllReturnsSportTypesSortedByName() {
        when(sportTypeRepository.findAll(Sort.by("bezeichnung")))
                .thenReturn(List.of(sportType(2, "Basketball"), sportType(1, "Fußball")));

        List<SportTypeResponse> result = sportTypeService.findAll();

        assertThat(result).containsExactly(
                new SportTypeResponse(2, "Basketball"),
                new SportTypeResponse(1, "Fußball"));
    }

    @Test
    void findAllReturnsEmptyListWhenNoSportTypesExist() {
        when(sportTypeRepository.findAll(Sort.by("bezeichnung"))).thenReturn(List.of());

        assertThat(sportTypeService.findAll()).isEmpty();
    }

}
