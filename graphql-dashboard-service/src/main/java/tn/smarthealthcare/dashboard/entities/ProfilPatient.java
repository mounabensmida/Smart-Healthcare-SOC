package tn.smarthealthcare.dashboard.entities;

import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** Fiche d'identité médicale d'un patient (données fictives). Même identifiant que Patient. */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ProfilPatient {
    @Id
    private String patientId;
    private LocalDate dateNaissance;
    private String sexe;             // F ou M
    private String groupeSanguin;
    private String allergies;
    private String antecedents;
    private String ville;
    private String adresse;
    private String telephone;
    private String contactUrgence;
    private String medecinTraitant;
}
