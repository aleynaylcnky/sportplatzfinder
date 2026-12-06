package de.sportplatzfinder.backend.services;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.sportplatzfinder.backend.model.Sportart;
import de.sportplatzfinder.backend.repository.SportartRepository;

@Service
public class SportTypeService {

    private final SportartRepository sportTypeRepository;

    public SportTypeService(SportartRepository sportTypeRepository) {
        this.sportTypeRepository = sportTypeRepository;
    }

    // ---------- Request / Response ----------

    public record SportTypeResponse(long id, String name) {
    }

    /** Alle Sportarten alphabetisch sortiert, z. B. für Suchfilter und das Einreichungsformular. */
    @Transactional(readOnly = true)
    public List<SportTypeResponse> findAll() {
        return sportTypeRepository.findAll(Sort.by("bezeichnung")).stream()
                .map(SportTypeService::toResponse)
                .toList();
    }

    // ---------- Hilfsmethoden ----------

    private static SportTypeResponse toResponse(Sportart sportType) {
        return new SportTypeResponse(sportType.getId(), sportType.getBezeichnung());
    }

}
