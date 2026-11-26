package tn.smarthealthcare.dossier.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * Garantie : taux de remboursement d'une prise en charge pour une lettre-clé.
 * Pas de garantie pour une lettre-clé = prestation non couverte.
 */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Garantie {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String priseEnCharge;    // ex : CNAM-PUBLIQUE, MUTUELLE
    @Enumerated(EnumType.STRING)
    private LettreCle lettreCle;
    private double taux;             // en % (ex : 80)
    private double plafondAnnuel;    // 0 = pas de plafond
}
