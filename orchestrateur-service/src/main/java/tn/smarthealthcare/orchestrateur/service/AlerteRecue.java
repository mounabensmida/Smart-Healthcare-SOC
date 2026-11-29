package tn.smarthealthcare.orchestrateur.service;

/** Alerte reçue du service gRPC (niveau : ATTENTION ou CRITIQUE). */
public record AlerteRecue(String identifiantPatient, String type, String niveau, String message) {
}
