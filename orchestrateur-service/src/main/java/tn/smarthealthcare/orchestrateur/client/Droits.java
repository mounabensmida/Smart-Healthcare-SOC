package tn.smarthealthcare.orchestrateur.client;

import java.util.List;

/** Résultat de verifierDroitsCNAM vu par l'orchestrateur. statut : ELIGIBLE ou REFUSE. */
public record Droits(String statut, double montantRembourse, List<String> motifs) {
}
