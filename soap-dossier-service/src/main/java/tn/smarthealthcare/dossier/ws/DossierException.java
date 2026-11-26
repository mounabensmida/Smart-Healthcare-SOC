package tn.smarthealthcare.dossier.ws;

import jakarta.xml.ws.WebFault;

/**
 * Erreur métier du web service : JAX-WS la transforme automatiquement en SOAP Fault
 * (ex : patient inconnu, acte déjà facturé, transition de statut interdite).
 */
@WebFault(name = "DossierFault")
public class DossierException extends Exception {

    public DossierException(String message) {
        super(message);
    }
}
