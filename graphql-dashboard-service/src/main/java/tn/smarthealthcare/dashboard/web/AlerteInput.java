package tn.smarthealthcare.dashboard.web;

import tn.smarthealthcare.dashboard.entities.NiveauAlerte;
import tn.smarthealthcare.dashboard.entities.TypeAlerte;

/** Correspond au type « input AlerteInput » du schéma. */
public record AlerteInput(String patientId, TypeAlerte type, NiveauAlerte niveau, String message) {
}
