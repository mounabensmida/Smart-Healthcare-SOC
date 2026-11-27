package tn.smarthealthcare.dashboard.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/** Élément de l'historique de soins (consultation, examen, hospitalisation...). */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Soin {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String patientId;
    private LocalDate date;
    private String type;
    private String description;
}
