package tn.smarthealthcare.dashboard.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class Alerte {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String patientId;
    @Enumerated(EnumType.STRING)
    private TypeAlerte type;
    @Enumerated(EnumType.STRING)
    private NiveauAlerte niveau;
    private String message;
    private LocalDateTime date;
}
