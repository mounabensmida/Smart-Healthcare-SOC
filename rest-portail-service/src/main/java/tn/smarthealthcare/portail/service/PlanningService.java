package tn.smarthealthcare.portail.service;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import tn.smarthealthcare.portail.entities.Creneau;
import tn.smarthealthcare.portail.entities.Disponibilite;
import tn.smarthealthcare.portail.entities.StatutCreneau;
import tn.smarthealthcare.portail.repositories.CreneauRepository;
import tn.smarthealthcare.portail.repositories.DisponibiliteRepository;

import java.time.LocalDate;
import java.time.LocalDateTime;

/** Génère les créneaux des prochains jours à partir des disponibilités hebdomadaires d'un médecin. */
@Service
public class PlanningService {

    @Autowired
    private DisponibiliteRepository disponibiliteRepository;
    @Autowired
    private CreneauRepository creneauRepository;

    /** @return le nombre de créneaux créés (les créneaux déjà existants ne sont pas dupliqués) */
    public int genererCreneaux(Long medecinId, int jours) {
        int crees = 0;
        for (Disponibilite dispo : disponibiliteRepository.findByMedecinId(medecinId)) {
            for (int i = 0; i < jours; i++) {
                LocalDate date = LocalDate.now().plusDays(i);
                if (date.getDayOfWeek() != dispo.getJour()) {
                    continue;
                }
                LocalDateTime debut = date.atTime(dispo.getHeureDebut());
                while (!debut.plusMinutes(dispo.getDureeMinutes()).isAfter(date.atTime(dispo.getHeureFin()))) {
                    if (debut.isAfter(LocalDateTime.now()) && !creneauRepository.existsByMedecinIdAndDebut(medecinId, debut)) {
                        creneauRepository.save(new Creneau(null, medecinId, debut,
                                debut.plusMinutes(dispo.getDureeMinutes()), StatutCreneau.DISPONIBLE, null));
                        crees++;
                    }
                    debut = debut.plusMinutes(dispo.getDureeMinutes());
                }
            }
        }
        return crees;
    }
}
