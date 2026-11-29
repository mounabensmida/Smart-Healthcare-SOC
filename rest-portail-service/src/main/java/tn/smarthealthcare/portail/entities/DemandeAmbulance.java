package tn.smarthealthcare.portail.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Demande d'envoi d'une ambulance au domicile d'un patient (alerte critique, partie A). Envoi simulé. */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class DemandeAmbulance {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long patientId;
    private String identifiantPatient;
    private String adresse;
    private String motif;            // type d'alerte : CRISE_CARDIAQUE, DETRESSE_RESPIRATOIRE, CHUTE...
    private String statut;           // ENVOYEE
    private String demandeur;        // compte qui a fait la demande (orchestrateur)
    private LocalDateTime dateDemande;
}
