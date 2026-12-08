package de.sportplatzfinder.backend.services;

import java.util.List;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import de.sportplatzfinder.backend.model.Sportart;
import de.sportplatzfinder.backend.repository.SportartRepository;

@Service
public class SportartService {

    private final SportartRepository sportartRepository;

    public SportartService(SportartRepository sportartRepository) {
        this.sportartRepository = sportartRepository;
    }

    // ---------- Anfrage / Antwort ----------

    public record SportartAntwort(long id, String name) {
    }

    /** Alle Sportarten alphabetisch sortiert, z. B. für Suchfilter und das Einreichungsformular. */
    @Transactional(readOnly = true)
    public List<SportartAntwort> alleLaden() {
        return sportartRepository.findAll(Sort.by("bezeichnung")).stream()
                .map(SportartService::zuAntwort)
                .toList();
    }

    // ---------- Hilfsmethoden ----------

    private static SportartAntwort zuAntwort(Sportart sportart) {
        return new SportartAntwort(sportart.getId(), sportart.getBezeichnung());
    }

}
