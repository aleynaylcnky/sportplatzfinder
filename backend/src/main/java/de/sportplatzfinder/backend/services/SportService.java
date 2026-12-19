package de.sportplatzfinder.backend.services;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.sportplatzfinder.backend.model.Sport;
import de.sportplatzfinder.backend.repository.SportRepository;

@Service
public class SportService {

    private final SportRepository sportRepository;

    public SportService(SportRepository sportRepository) {
        this.sportRepository = sportRepository;
    }

    // ---------- Request / Response ----------

    public record SportResponse(long id, String name) {
    }

    /** Returns all sports sorted alphabetically, e.g. for search filters and the submission form. */
    @Transactional(readOnly = true)
    public List<SportResponse> findAll() {
        return sportRepository.findAll(Sort.by("name")).stream()
                .map(SportService::toResponse)
                .toList();
    }

    // ---------- Helper methods ----------

    private static SportResponse toResponse(Sport sport) {
        return new SportResponse(sport.getId(), sport.getName());
    }

}
