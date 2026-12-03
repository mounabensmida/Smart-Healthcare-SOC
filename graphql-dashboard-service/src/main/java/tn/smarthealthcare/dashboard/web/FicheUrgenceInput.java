package tn.smarthealthcare.dashboard.web;

import tn.smarthealthcare.dashboard.entities.ActionUrgence;
import tn.smarthealthcare.dashboard.entities.NiveauAlerte;
import tn.smarthealthcare.dashboard.entities.TypeAlerte;

import java.util.List;

/** Argument de la mutation creerFicheUrgence (type « input » du schéma) ; date facultative (ISO). */
public record FicheUrgenceInput(String patientId, TypeAlerte type, NiveauAlerte niveau, String message,
                                String droits, List<String> motifsRefus, Double montantRembourse,
                                ActionUrgence action, String reference, String date) {
}
