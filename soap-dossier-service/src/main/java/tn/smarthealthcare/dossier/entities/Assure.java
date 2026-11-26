package tn.smarthealthcare.dossier.entities;

import jakarta.persistence.*;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/** Assuré social CNAM (données fictives). */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@XmlAccessorType(XmlAccessType.FIELD)
public class Assure {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true)
    private String identifiantPatient;   // identifiant unique du patient (IUP)
    private String matriculeAssure;      // matricule CNAM
    @Enumerated(EnumType.STRING)
    private Filiere filiere;
    private String priseEnCharge;        // prise en charge par défaut (ex : CNAM-PRIVEE)
    @Temporal(TemporalType.DATE)
    private Date dateFinDroits;
    private boolean actif;
}
