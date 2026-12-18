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

import de.sportplatzfinder.backend.model.SportType;
import de.sportplatzfinder.backend.repository.SportTypeRepository;
import de.sportplatzfinder.backend.services.SportTypeService.SportTypeResponse;

@ExtendWith(MockitoExtension.class)
class SportTypeServiceTest {

    @Mock
    private SportTypeRepository sportTypeRepository;

    @InjectMocks
    private SportTypeService sportTypeService;

    private static SportType sportType(long id, String name) {
        SportType sportType = new SportType(name);
        ReflectionTestUtils.setField(sportType, "id", id);
        return sportType;
    }

    @Test
    void getAllReturnsSportTypesSortedAlphabetically() {
        when(sportTypeRepository.findAll(Sort.by("name")))
                .thenReturn(List.of(sportType(2, "Basketball"), sportType(1, "Fußball")));

        List<SportTypeResponse> result = sportTypeService.getAll();

        assertThat(result).containsExactly(
                new SportTypeResponse(2, "Basketball"),
                new SportTypeResponse(1, "Fußball"));
    }

    @Test
    void getAllReturnsEmptyListWhenNoSportTypesExist() {
        when(sportTypeRepository.findAll(Sort.by("name"))).thenReturn(List.of());

        assertThat(sportTypeService.getAll()).isEmpty();
    }

}
