package tn.smarthealthcare.portail.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/** Historique des modifications d'un rendez-vous : qui, quand, quoi. */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class HistoriqueRendezVous {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long rendezVousId;
    private LocalDateTime date;
    private String auteur;
    private String action;
}
