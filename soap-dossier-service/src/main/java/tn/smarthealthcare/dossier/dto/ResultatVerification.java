package tn.smarthealthcare.dossier.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tn.smarthealthcare.dossier.entities.MotifRefus;

import java.util.ArrayList;
import java.util.List;

/** Réponse de verifierDroitsCNAM : éligibilité, montants et motifs de refus éventuels. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@XmlAccessorType(XmlAccessType.FIELD)
public class ResultatVerification {
    private boolean eligible;
    private String identifiantPatient;
    private String priseEnCharge;
    private double taux;
    private double montantActe;
    private double montantRembourse;
    private List<MotifRefus> motifs = new ArrayList<>();
}
