package tn.smarthealthcare.dossier.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;
import tn.smarthealthcare.dossier.entities.ActeMedical;
import tn.smarthealthcare.dossier.entities.FeuilleSoins;

import java.util.List;

/** Réponse de consulterHistoriqueMedical : actes et feuilles certifiées (EMISE ou VALIDEE). */
@Data
@NoArgsConstructor
@AllArgsConstructor
@XmlAccessorType(XmlAccessType.FIELD)
public class HistoriqueMedical {
    private String identifiantPatient;
    private List<ActeMedical> actes;
    private List<FeuilleSoins> feuilles;
}
