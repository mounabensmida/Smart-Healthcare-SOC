package tn.smarthealthcare.dossier.entities;

import jakarta.persistence.*;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/** Feuille de soins : regroupe des actes d'un patient, certifiée par une empreinte SHA-256. */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@XmlAccessorType(XmlAccessType.FIELD)
public class FeuilleSoins {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String numero;               // ex : FS-1
    private String identifiantPatient;
    private String priseEnCharge;
    @Enumerated(EnumType.STRING)
    private StatutFeuille statut;
    private double montantTotal;
    private double montantRembourse;
    @Temporal(TemporalType.TIMESTAMP)
    private Date dateEmission;
    private String empreinte;            // certification : SHA-256 du contenu
    private String motifRejet;
}
