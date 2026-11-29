package tn.smarthealthcare.dashboard.entities;

import jakarta.persistence.*;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;
import java.util.List;

/** Fiche d'intervention d'urgence : alerte gRPC + droits SOAP + action REST (partie A). */
@Entity
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FicheUrgence {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String patientId;
    @Enumerated(EnumType.STRING)
    private TypeAlerte type;
    @Enumerated(EnumType.STRING)
    private NiveauAlerte niveau;
    private String message;
    private String droits;
    @ElementCollection(fetch = FetchType.EAGER)
    private List<String> motifsRefus;
    private double montantRembourse;
    @Enumerated(EnumType.STRING)
    private ActionUrgence action;
    private String reference;
    private LocalDateTime date;
}
