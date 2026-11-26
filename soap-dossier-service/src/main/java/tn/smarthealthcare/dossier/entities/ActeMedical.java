package tn.smarthealthcare.dossier.entities;

import jakarta.persistence.*;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/** Acte médical enregistré (coté par une lettre-clé et un coefficient). */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@XmlAccessorType(XmlAccessType.FIELD)
public class ActeMedical {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String reference;            // ex : ACT-1
    private String identifiantPatient;
    private String praticien;
    @Enumerated(EnumType.STRING)
    private LettreCle lettreCle;
    private double coefficient;
    private double montant;              // valeur de la lettre-clé x coefficient
    @Temporal(TemporalType.TIMESTAMP)
    private Date dateActe;
    private String numeroFeuille;        // null tant que l'acte n'est pas facturé
}
