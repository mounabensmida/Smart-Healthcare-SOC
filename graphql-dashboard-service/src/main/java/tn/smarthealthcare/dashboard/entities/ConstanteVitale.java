package tn.smarthealthcare.dashboard.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Table(indexes = @Index(columnList = "patientId, date"))   // lecture rapide des dernières mesures d'un patient
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ConstanteVitale {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String patientId;
    private int frequenceCardiaque;   // battements par minute
    private int saturationO2;         // %
    private double temperature;       // °C
    private LocalDateTime date;
}
