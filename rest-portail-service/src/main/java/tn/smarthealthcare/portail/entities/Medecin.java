package tn.smarthealthcare.portail.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Medecin {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String compte;
    private String nom;
    private String specialite;
    private String lettreCle;     // cotation de la consultation (C ou CS)
    private double coefficient;
}
