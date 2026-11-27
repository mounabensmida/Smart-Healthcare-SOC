package tn.smarthealthcare.dashboard.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Patient suivi par l'hôpital. L'id est l'identifiant patient (le même que dans le service SOAP). */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Patient {
    @Id
    private String id;
    private String nom;
    private String prenom;
    private String service;          // service hospitalier (ex : Cardiologie)
    private String pathologie;
    @Enumerated(EnumType.STRING)
    private NiveauRisque niveauRisque;
}
