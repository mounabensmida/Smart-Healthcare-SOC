package tn.smarthealthcare.orchestrateur.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Une prise en charge = le traitement d'une alerte gRPC par le workflow.
 * Chaque étape enregistre son résultat : on sait toujours où le traitement en est.
 */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class PriseEnCharge {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    // ① alerte reçue (gRPC)
    private String identifiantPatient;
    private String typeAlerte;
    private String niveau;
    private String message;
    // ② droits d'assurance (SOAP) : ELIGIBLE, REFUSE ou NON_VERIFIES
    private String droits;
    private String motifsRefus;
    private double montantRembourse;
    // ③ action déclenchée (REST) : AMBULANCE ou RENDEZ_VOUS, et sa référence (ou ECHEC)
    private String action;
    private String reference;
    // ④ fiche publiée sur le tableau de bord (GraphQL)
    private String ficheId;
    // TERMINEE si les 4 étapes ont réussi, sinon PARTIELLE (voir erreurs)
    private String etat;
    @Column(length = 1000)
    private String erreurs;
    private LocalDateTime dateReception;
    private LocalDateTime dateFin;

    // Suivi de l'intervention : ENVOYEE, EN_ROUTE, SUR_PLACE, CLOTUREE (ambulance), PROGRAMME (rendez-vous),
    // ECHEC (action non déclenchée) ou RATTACHEE (alerte ajoutée à une intervention déjà en cours)
    private String statutIntervention;
    // pour une alerte RATTACHEE : numéro de la prise en charge qui a déclenché l'intervention
    private Long interventionId;
    private LocalDateTime dateCloture;
}
