package de.sportplatzfinder.backend.services;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.sportplatzfinder.backend.model.SportType;
import de.sportplatzfinder.backend.repository.SportTypeRepository;

@Service
public class SportTypeService {

    private final SportTypeRepository sportTypeRepository;

    public SportTypeService(SportTypeRepository sportTypeRepository) {
        this.sportTypeRepository = sportTypeRepository;
    }

    // ---------- Request / Response ----------

    public record SportTypeResponse(long id, String name) {
    }

    /** Alle Sportarten alphabetisch sortiert, z. B. für Suchfilter und das Einreichungsformular. */
    @Transactional(readOnly = true)
    public List<SportTypeResponse> getAll() {
        return sportTypeRepository.findAll(Sort.by("name")).stream()
                .map(SportTypeService::toResponse)
                .toList();
    }

    // ---------- Hilfsmethoden ----------

    private static SportTypeResponse toResponse(SportType sportType) {
        return new SportTypeResponse(sportType.getId(), sportType.getName());
    }

}
