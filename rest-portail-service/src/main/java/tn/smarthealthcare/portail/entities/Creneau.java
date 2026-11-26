package tn.smarthealthcare.portail.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * Créneau de consultation. Le champ @Version (verrou optimiste) empêche deux réservations
 * simultanées du même créneau : la deuxième mise à jour échoue.
 */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Creneau {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long medecinId;
    private LocalDateTime debut;
    private LocalDateTime fin;
    @Enumerated(EnumType.STRING)
    private StatutCreneau statut;
    @Version
    private Long version;
}
