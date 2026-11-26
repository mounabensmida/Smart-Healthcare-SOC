package tn.smarthealthcare.portail.entities;

import jakarta.persistence.*;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.DayOfWeek;
import java.time.LocalTime;

/** Horaire de disponibilité hebdomadaire d'un médecin (ex : lundi 09:00-12:00, créneaux de 30 min). */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Disponibilite {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long medecinId;
    @NotNull
    @Enumerated(EnumType.STRING)
    private DayOfWeek jour;
    @NotNull
    private LocalTime heureDebut;
    @NotNull
    private LocalTime heureFin;
    @Min(10)
    @Max(120)
    private int dureeMinutes;
}
