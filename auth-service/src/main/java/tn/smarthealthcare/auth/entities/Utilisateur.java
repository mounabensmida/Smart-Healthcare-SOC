package tn.smarthealthcare.auth.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Compte utilisateur : identifiant, mot de passe chiffré (BCrypt) et rôle. */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Utilisateur {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(unique = true)
    private String identifiant;
    private String motDePasse;
    private String role;      // PATIENT, MEDECIN ou ADMINISTRATEUR
}
