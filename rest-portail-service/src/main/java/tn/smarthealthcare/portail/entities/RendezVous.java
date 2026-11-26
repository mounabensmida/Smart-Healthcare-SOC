package tn.smarthealthcare.portail.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class RendezVous {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long patientId;
    private Long medecinId;
    private Long creneauId;
    private LocalDateTime debut;
    private String motif;
    @Enumerated(EnumType.STRING)
    private StatutRendezVous statut;
    private String statutAssurance;      // ELIGIBLE, EN_ATTENTE (SOAP indisponible) ou REFUSE
    private double montantRembourse;     // calculé par le service SOAP
    private LocalDateTime dateCreation;
}
