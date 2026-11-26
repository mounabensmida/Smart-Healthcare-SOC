package tn.smarthealthcare.portail.soap;

import io.github.resilience4j.circuitbreaker.annotation.CircuitBreaker;
import jakarta.xml.ws.BindingProvider;
import jakarta.xml.ws.handler.MessageContext;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tn.smarthealthcare.portail.entities.Medecin;
import tn.smarthealthcare.portail.entities.Patient;
import tn.smarthealthcare.portail.soap.stub.DossierPatientService;
import tn.smarthealthcare.portail.soap.stub.DossierPatientWS;
import tn.smarthealthcare.portail.soap.stub.LettreCle;
import tn.smarthealthcare.portail.soap.stub.ResultatVerification;

import java.util.List;
import java.util.Map;

/**
 * Client SOAP (proxy généré par wsimport, comme dans le cours) : appelle verifierDroitsCNAM
 * sur le service Dossier Patient. Le portail ne dépend que du WSDL, pas du code du service SOAP.
 */
@Component
public class DossierSoapClient {

    private final DossierPatientWS service = new DossierPatientWS();   // WSDL lu dans resources/wsdl

    @Value("${dossier.soap.url}")
    private String url;

    /**
     * Vérifie la couverture d'assurance du patient pour la consultation du médecin.
     * Si le service SOAP ne répond pas, le circuit breaker appelle serviceIndisponible().
     */
    @CircuitBreaker(name = "dossierSoap", fallbackMethod = "serviceIndisponible")
    public VerificationAssurance verifierDroits(Patient patient, Medecin medecin, String utilisateur) {
        DossierPatientService port = service.getDossierPatientServicePort();
        Map<String, Object> contexte = ((BindingProvider) port).getRequestContext();
        contexte.put(BindingProvider.ENDPOINT_ADDRESS_PROPERTY, url);
        contexte.put("com.sun.xml.ws.connect.timeout", 2000);   // délais en millisecondes
        contexte.put("com.sun.xml.ws.request.timeout", 3000);
        contexte.put(MessageContext.HTTP_REQUEST_HEADERS, Map.of("X-Utilisateur", List.of(utilisateur)));

        ResultatVerification resultat = port.verifierDroitsCNAM(patient.getIdentifiantPatient(),
                patient.getMatriculeAssure(), LettreCle.valueOf(medecin.getLettreCle()), medecin.getCoefficient());

        List<String> motifs = resultat.getMotifs().stream().map(Enum::name).toList();
        return new VerificationAssurance(resultat.isEligible() ? "ELIGIBLE" : "REFUSE",
                resultat.getMontantRembourse(), motifs);
    }

    /** Méthode de repli : la décision est différée (rendez-vous EN_ATTENTE, revérifié plus tard). */
    public VerificationAssurance serviceIndisponible(Patient patient, Medecin medecin, String utilisateur, Throwable erreur) {
        System.out.println("Service SOAP indisponible : " + erreur.getClass().getSimpleName());
        return new VerificationAssurance("EN_ATTENTE", 0, List.of());
    }
}
