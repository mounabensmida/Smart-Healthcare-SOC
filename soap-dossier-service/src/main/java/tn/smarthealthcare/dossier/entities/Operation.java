package tn.smarthealthcare.dossier.entities;

import jakarta.persistence.*;
import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

/**
 * Traçabilité : chaque opération du web service est enregistrée (qui, quand, quoi).
 * La référence est un identifiant technique, jamais une donnée médicale.
 */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
@XmlAccessorType(XmlAccessType.FIELD)
public class Operation {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Temporal(TemporalType.TIMESTAMP)
    private Date dateOperation;
    private String utilisateur;
    private String type;          // ex : VERIFICATION_DROITS
    private String reference;     // ex : identifiant patient, numéro de feuille
}
