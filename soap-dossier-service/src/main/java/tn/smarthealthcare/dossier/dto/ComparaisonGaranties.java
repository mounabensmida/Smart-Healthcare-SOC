package tn.smarthealthcare.dossier.dto;

import jakarta.xml.bind.annotation.XmlAccessType;
import jakarta.xml.bind.annotation.XmlAccessorType;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/** Réponse de comparerGaranties : les deux prises en charge et la plus avantageuse. */
@Data
@NoArgsConstructor
@AllArgsConstructor
@XmlAccessorType(XmlAccessType.FIELD)
public class ComparaisonGaranties {
    private ResultatVerification garantieA;
    private ResultatVerification garantieB;
    private String recommandation;   // code de la meilleure prise en charge, EQUIVALENTES ou AUCUNE
}
