package tn.smarthealthcare.orchestrateur.client;

import jakarta.xml.ws.BindingProvider;
import jakarta.xml.ws.handler.MessageContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.smarthealthcare.orchestrateur.soap.stub.DossierPatientService;
import tn.smarthealthcare.orchestrateur.soap.stub.DossierPatientWS;
import tn.smarthealthcare.orchestrateur.soap.stub.LettreCle;
import tn.smarthealthcare.orchestrateur.soap.stub.ResultatVerification;

import java.util.List;
import java.util.Map;

/** Étape ② : client SOAP généré par wsimport (comme le cours), appelle verifierDroitsCNAM. */
@Component
public class DossierSoapClient {

    private final DossierPatientWS service = new DossierPatientWS();   // WSDL lu dans resources/wsdl

    @Value("${dossier.soap.url}")
    private String url;

    /** lettreCle : V (intervention à domicile, ambulance) ou C (consultation). */
    public Droits verifierDroits(String identifiantPatient, String matricule, String lettreCle, String utilisateur) {
        DossierPatientService port = service.getDossierPatientServicePort();
        Map<String, Object> contexte = ((BindingProvider) port).getRequestContext();
        contexte.put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, url);
        contexte.put("com.sun.xml.ws.connect.timeout", 2000);   // délais en millisecondes
        contexte.put("com.sun.xml.ws.request.timeout", 3000);
        contexte.put(MessageContext.HTTP_REQUEST_HEADERS, Map.of("X-Utilisateur", List.of(utilisateur)));   // traçabilité

        ResultatVerification resultat = port.verifierDroitsCNAM(identifiantPatient, matricule, LettreCle.valueOf(lettreCle), 1);
        List<String> motifs = resultat.getMotifs().stream().map(Enum::name).toList();
        return new Droits(resultat.isEligible() ? "ELIGIBLE" : "REFUSE", resultat.getMontantRembourse(), motifs);
    }
}
