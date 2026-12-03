package tn.smarthealthcare.dashboard.web;

/** Argument de la mutation enregistrerConstantes (type « input ConstanteInput » du schéma). */
public record ConstanteInput(String patientId, int frequenceCardiaque, int saturationO2, double temperature, String date) {
}
