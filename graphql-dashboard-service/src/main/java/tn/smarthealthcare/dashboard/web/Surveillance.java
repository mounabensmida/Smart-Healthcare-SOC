package tn.smarthealthcare.dashboard.web;

import tn.smarthealthcare.dashboard.entities.ConstanteVitale;
import tn.smarthealthcare.dashboard.entities.Patient;

import java.util.List;

/** Type « Surveillance » du schéma : un patient, sa dernière mesure et ses valeurs récentes. */
public record Surveillance(Patient patient, ConstanteVitale derniere, List<Integer> frequences, List<Integer> saturations) {
}
