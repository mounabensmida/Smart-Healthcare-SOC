package tn.smarthealthcare.dossier.ws;

import jakarta.annotation.Resource;
import jakarta.jws.WebMethod;
import jakarta.jws.WebParam;
import jakarta.jws.WebService;
import jakarta.xml.ws.WebServiceContext;
import jakarta.xml.ws.handler.MessageContext;
import tn.smarthealthcare.dossier.dto.ComparaisonGaranties;
import tn.smarthealthcare.dossier.dto.HistoriqueMedical;
import tn.smarthealthcare.dossier.dto.ResultatVerification;
import tn.smarthealthcare.dossier.entities.*;
import tn.smarthealthcare.dossier.repositories.*;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.*;

/**
 * POJO annoté JAX-WS : le service « Dossier Patient Informatisé et Facturation Assurance ».
 * Le WSDL est généré automatiquement : http://localhost:8081/DossierPatientWS?wsdl
 */
@WebService(serviceName = "DossierPatientWS")
public class DossierPatientService {

    private static final List<StatutFeuille> CERTIFIEES = List.of(StatutFeuille.EMISE, StatutFeuille.VALIDEE);

    private final AssureRepository assureRepository;
    private final GarantieRepository garantieRepository;
    private final ActeMedicalRepository acteRepository;
    private final FeuilleSoinsRepository feuilleRepository;
    private final OperationRepository operationRepository;

    // Injecté par JAX-WS : donne accès aux en-têtes HTTP de la requête (utilisateur pour la traçabilité)
    @Resource
    private WebServiceContext context;

    public DossierPatientService(AssureRepository assureRepository, GarantieRepository garantieRepository,
                                 ActeMedicalRepository acteRepository, FeuilleSoinsRepository feuilleRepository,
                                 OperationRepository operationRepository) {
        this.assureRepository = assureRepository;
        this.garantieRepository = garantieRepository;
        this.acteRepository = acteRepository;
        this.feuilleRepository = feuilleRepository;
        this.operationRepository = operationRepository;
    }

    /** Vérifie les droits d'assurance et la couverture d'un patient pour une prestation. */
    @WebMethod
    public ResultatVerification verifierDroitsCNAM(@WebParam(name = "identifiantPatient") String identifiantPatient,
                                                   @WebParam(name = "matriculeAssure") String matriculeAssure,
                                                   @WebParam(name = "lettreCle") LettreCle lettreCle,
                                                   @WebParam(name = "coefficient") double coefficient) {
        tracer("VERIFICATION_DROITS", identifiantPatient);
        Assure assure = assureRepository.findByIdentifiantPatient(identifiantPatient).orElse(null);
        if (assure == null) {
            return refus(identifiantPatient, MotifRefus.PATIENT_NON_ELIGIBLE);
        }
        if (!assure.getMatriculeAssure().equals(matriculeAssure)) {
            return refus(identifiantPatient, MotifRefus.INFORMATIONS_INVALIDES);
        }
        ResultatVerification resultat = calculer(assure, assure.getPriseEnCharge(), lettreCle, coefficient);
        if (!assure.isActif()) {
            resultat.getMotifs().add(MotifRefus.PATIENT_NON_ELIGIBLE);
        }
        if (assure.getDateFinDroits().before(new Date())) {
            resultat.getMotifs().add(MotifRefus.DROITS_EXPIRES);
        }
        resultat.setEligible(resultat.getMotifs().isEmpty());
        if (!resultat.isEligible()) {
            resultat.setMontantRembourse(0);
        }
        return resultat;
    }

    /** Enregistre formellement un acte médical. */
    @WebMethod
    public ActeMedical enregistrerActeMedical(@WebParam(name = "identifiantPatient") String identifiantPatient,
                                              @WebParam(name = "praticien") String praticien,
                                              @WebParam(name = "lettreCle") LettreCle lettreCle,
                                              @WebParam(name = "coefficient") double coefficient) throws DossierException {
        tracer("ENREGISTREMENT_ACTE", identifiantPatient);
        assureExistant(identifiantPatient);
        if (lettreCle == null || coefficient <= 0) {
            throw new DossierException("Lettre-clé et coefficient positif obligatoires");
        }
        ActeMedical acte = new ActeMedical(null, null, identifiantPatient, praticien, lettreCle, coefficient,
                lettreCle.getValeur() * coefficient, new Date(), null);
        acte = acteRepository.save(acte);
        acte.setReference("ACT-" + acte.getId());
        return acteRepository.save(acte);
    }

    /** Émet une feuille de soins certifiée à partir d'actes non encore facturés. */
    @WebMethod
    public FeuilleSoins emettreFeuilleDeSoins(@WebParam(name = "identifiantPatient") String identifiantPatient,
                                              @WebParam(name = "referenceActe") List<String> referencesActes,
                                              @WebParam(name = "brouillon") boolean brouillon) throws DossierException {
        tracer("EMISSION_FEUILLE", identifiantPatient);
        Assure assure = assureExistant(identifiantPatient);
        if (referencesActes == null || referencesActes.isEmpty()) {
            throw new DossierException("Au moins un acte est obligatoire");
        }
        List<ActeMedical> actes = new ArrayList<>();
        for (String reference : referencesActes) {
            ActeMedical acte = acteRepository.findByReference(reference)
                    .orElseThrow(() -> new DossierException("Acte introuvable : " + reference));
            if (!acte.getIdentifiantPatient().equals(identifiantPatient)) {
                throw new DossierException("L'acte " + reference + " n'appartient pas à ce patient");
            }
            if (acte.getNumeroFeuille() != null) {
                throw new DossierException("L'acte " + reference + " est déjà facturé (" + acte.getNumeroFeuille() + ")");
            }
            actes.add(acte);
        }

        FeuilleSoins feuille = new FeuilleSoins();
        feuille.setIdentifiantPatient(identifiantPatient);
        feuille.setPriseEnCharge(assure.getPriseEnCharge());
        for (ActeMedical acte : actes) {
            double taux = garantieRepository.findByPriseEnChargeAndLettreCle(assure.getPriseEnCharge(), acte.getLettreCle())
                    .map(Garantie::getTaux).orElse(0.0);
            feuille.setMontantTotal(feuille.getMontantTotal() + acte.getMontant());
            feuille.setMontantRembourse(feuille.getMontantRembourse() + acte.getMontant() * taux / 100);
        }
        feuille.setStatut(StatutFeuille.BROUILLON);
        feuille = feuilleRepository.save(feuille);
        feuille.setNumero("FS-" + feuille.getId());
        if (!brouillon) {
            emettre(feuille);
        }
        for (ActeMedical acte : actes) {
            acte.setNumeroFeuille(feuille.getNumero());
            acteRepository.save(acte);
        }
        return feuilleRepository.save(feuille);
    }

    /** Change le statut d'une feuille de soins (transitions contrôlées). */
    @WebMethod
    public FeuilleSoins changerStatutFeuille(@WebParam(name = "numeroFeuille") String numero,
                                             @WebParam(name = "nouveauStatut") StatutFeuille nouveauStatut,
                                             @WebParam(name = "motif") String motif) throws DossierException {
        tracer("CHANGEMENT_STATUT_FEUILLE", numero);
        FeuilleSoins feuille = feuilleRepository.findByNumero(numero)
                .orElseThrow(() -> new DossierException("Feuille de soins introuvable : " + numero));
        if (!feuille.getStatut().peutPasserA(nouveauStatut)) {
            throw new DossierException("Transition interdite : " + feuille.getStatut() + " -> " + nouveauStatut);
        }
        if (nouveauStatut == StatutFeuille.REJETEE && (motif == null || motif.isBlank())) {
            throw new DossierException("Un motif est obligatoire pour rejeter une feuille");
        }
        if (nouveauStatut == StatutFeuille.EMISE) {
            emettre(feuille);
        } else {
            feuille.setStatut(nouveauStatut);
        }
        feuille.setMotifRejet(nouveauStatut == StatutFeuille.REJETEE ? motif : null);
        return feuilleRepository.save(feuille);
    }

    /** Historique médical certifié : actes et feuilles EMISE ou VALIDEE du patient. */
    @WebMethod
    public HistoriqueMedical consulterHistoriqueMedical(@WebParam(name = "identifiantPatient") String identifiantPatient)
            throws DossierException {
        tracer("CONSULTATION_HISTORIQUE", identifiantPatient);
        assureExistant(identifiantPatient);
        return new HistoriqueMedical(identifiantPatient,
                acteRepository.findByIdentifiantPatientOrderByDateActeDesc(identifiantPatient),
                feuilleRepository.findByIdentifiantPatientAndStatutIn(identifiantPatient, CERTIFIEES));
    }

    /** Liste des actes médicaux d'un patient (du plus récent au plus ancien). */
    @WebMethod
    public List<ActeMedical> consulterActesPatient(@WebParam(name = "identifiantPatient") String identifiantPatient)
            throws DossierException {
        tracer("CONSULTATION_ACTES", identifiantPatient);
        assureExistant(identifiantPatient);
        return acteRepository.findByIdentifiantPatientOrderByDateActeDesc(identifiantPatient);
    }

    /** Compare les garanties de deux prises en charge pour une même prestation. */
    @WebMethod
    public ComparaisonGaranties comparerGaranties(@WebParam(name = "identifiantPatient") String identifiantPatient,
                                                  @WebParam(name = "lettreCle") LettreCle lettreCle,
                                                  @WebParam(name = "coefficient") double coefficient,
                                                  @WebParam(name = "priseEnChargeA") String priseEnChargeA,
                                                  @WebParam(name = "priseEnChargeB") String priseEnChargeB)
            throws DossierException {
        tracer("COMPARAISON_GARANTIES", identifiantPatient);
        Assure assure = assureExistant(identifiantPatient);
        for (String pec : List.of(priseEnChargeA, priseEnChargeB)) {
            if (!garantieRepository.existsByPriseEnCharge(pec)) {
                throw new DossierException("Prise en charge inconnue : " + pec);
            }
        }
        ResultatVerification a = calculer(assure, priseEnChargeA, lettreCle, coefficient);
        ResultatVerification b = calculer(assure, priseEnChargeB, lettreCle, coefficient);
        String recommandation;
        if (!a.isEligible() && !b.isEligible()) {
            recommandation = "AUCUNE";
        } else if (a.getMontantRembourse() > b.getMontantRembourse()) {
            recommandation = priseEnChargeA;
        } else if (b.getMontantRembourse() > a.getMontantRembourse()) {
            recommandation = priseEnChargeB;
        } else {
            recommandation = "EQUIVALENTES";
        }
        return new ComparaisonGaranties(a, b, recommandation);
    }

    /** Journal de traçabilité (filtré par utilisateur si renseigné). */
    @WebMethod
    public List<Operation> consulterJournal(@WebParam(name = "utilisateur") String utilisateur) {
        tracer("CONSULTATION_JOURNAL", utilisateur);
        if (utilisateur == null || utilisateur.isBlank()) {
            return operationRepository.findAllByOrderByDateOperationDesc();
        }
        return operationRepository.findByUtilisateurOrderByDateOperationDesc(utilisateur);
    }

    // ------------------------------------------------------------------ méthodes internes (non exposées)

    /** Calcule la couverture d'une prestation par une prise en charge (garantie, taux, plafond). */
    private ResultatVerification calculer(Assure assure, String priseEnCharge, LettreCle lettreCle, double coefficient) {
        ResultatVerification resultat = new ResultatVerification();
        resultat.setIdentifiantPatient(assure.getIdentifiantPatient());
        resultat.setPriseEnCharge(priseEnCharge);
        resultat.setMontantActe(lettreCle.getValeur() * coefficient);

        Garantie garantie = garantieRepository.findByPriseEnChargeAndLettreCle(priseEnCharge, lettreCle).orElse(null);
        if (garantie == null) {
            resultat.getMotifs().add(MotifRefus.PRESTATION_NON_COUVERTE);
        } else {
            resultat.setTaux(garantie.getTaux());
            resultat.setMontantRembourse(resultat.getMontantActe() * garantie.getTaux() / 100);
            double dejaRembourse = feuilleRepository.totalRembourse(assure.getIdentifiantPatient(), priseEnCharge, CERTIFIEES);
            if (garantie.getPlafondAnnuel() > 0
                    && dejaRembourse + resultat.getMontantRembourse() > garantie.getPlafondAnnuel()) {
                resultat.getMotifs().add(MotifRefus.PLAFOND_DEPASSE);
            }
        }
        resultat.setEligible(resultat.getMotifs().isEmpty());
        if (!resultat.isEligible()) {
            resultat.setMontantRembourse(0);
        }
        return resultat;
    }

    private ResultatVerification refus(String identifiantPatient, MotifRefus motif) {
        ResultatVerification resultat = new ResultatVerification();
        resultat.setIdentifiantPatient(identifiantPatient);
        resultat.getMotifs().add(motif);
        return resultat;
    }

    /** Passage au statut EMISE : date d'émission et certification (empreinte SHA-256). */
    private void emettre(FeuilleSoins feuille) {
        feuille.setStatut(StatutFeuille.EMISE);
        feuille.setDateEmission(new Date());
        feuille.setEmpreinte(sha256(feuille.getNumero() + "|" + feuille.getIdentifiantPatient() + "|"
                + feuille.getMontantTotal() + "|" + feuille.getMontantRembourse() + "|" + feuille.getDateEmission().getTime()));
    }

    private Assure assureExistant(String identifiantPatient) throws DossierException {
        return assureRepository.findByIdentifiantPatient(identifiantPatient)
                .orElseThrow(() -> new DossierException("Patient inconnu : " + identifiantPatient));
    }

    /** Traçabilité : l'utilisateur est transmis dans l'en-tête HTTP « X-Utilisateur » (Gateway ou service REST). */
    private void tracer(String type, String reference) {
        operationRepository.save(new Operation(null, new Date(), utilisateurCourant(), type, reference));
    }

    @SuppressWarnings("unchecked")
    private String utilisateurCourant() {
        if (context == null || context.getMessageContext() == null) {
            return "anonyme";
        }
        Map<String, List<String>> entetes =
                (Map<String, List<String>>) context.getMessageContext().get(MessageContext.HTTP_REQUEST_HEADERS);
        if (entetes != null) {
            for (Map.Entry<String, List<String>> entete : entetes.entrySet()) {
                if ("X-Utilisateur".equalsIgnoreCase(entete.getKey()) && !entete.getValue().isEmpty()) {
                    return entete.getValue().get(0);
                }
            }
        }
        return "anonyme";
    }

    private static String sha256(String contenu) {
        try {
            byte[] hash = MessageDigest.getInstance("SHA-256").digest(contenu.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(hash);
        } catch (Exception e) {
            throw new IllegalStateException(e);
        }
    }
}
