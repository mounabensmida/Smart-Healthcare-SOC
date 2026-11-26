package tn.smarthealthcare.portail.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Ordonnance {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @NotNull
    private Long patientId;
    private Long medecinId;
    private LocalDate date;
    @NotBlank
    private String medicaments;   // ex : "Médicament A 500 mg - 2 fois par jour - 7 jours"
    private String instructions;
}
