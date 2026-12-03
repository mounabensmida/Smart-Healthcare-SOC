# Smart Healthcare — Plateforme d'Hôpital Connecté (SOAP, REST, GraphQL, gRPC)

Projet Service Oriented Computing 2026-2027. Spring Boot 3.5, Java 17, Maven.

| Service | Technologie | Port | Contenu |
|---|---|---|---|
| `soap-dossier-service` | SOAP / JAX-WS | 8081 | Dossier patient et facturation assurance |
| `auth-service` | REST + JWT | 8083 | Connexion et émission des jetons |
| `rest-portail-service` | REST (Spring MVC) | 8082 | Portail patient et rendez-vous |
| `graphql-dashboard-service` | GraphQL (Spring for GraphQL) | 8084 | Tableau de bord médical |
| `grpc-telemetrie-service` | gRPC (Protobuf, HTTP/2) | 9090 | Télémétrie IoT et alertes temps réel |
| `orchestrateur-service` | Orchestration (partie A) | 8085 | Workflow alerte gRPC → SOAP → REST → GraphQL |
| `client-web` | Angular 22 + nginx | 4200 | Client Web (partie B) : un espace par rôle |
| `api-gateway` | Spring Cloud Gateway | 8090 | point d'entrée unique (8080 est pris par Oracle sur ce PC) |

## Lancer sans Docker

Spring Tools : *File → Import → Existing Maven Projects* → sélectionner ce dossier, puis démarrer les
applications depuis le Boot Dashboard (bases H2 en mémoire, aucune installation nécessaire).

## Lancer avec Docker

Prérequis : Docker Desktop démarré.

```bash
mvn package -DskipTests      # compile les 7 jars (à refaire après chaque modification du code)
cd client-web; npm install; npm run build; cd ..   # compile le client Web (Node 22 ou plus)
docker compose up --build    # 5 bases PostgreSQL + 7 services + client Web
```

- Accès : le client Web `http://localhost:4200`, la Gateway `http://localhost:8090` et le serveur gRPC
  `localhost:9090` (capteurs IoT) ;
  les autres services et les bases sont sur le réseau interne.
- Chaque service a sa propre base PostgreSQL ; les données sont conservées dans des volumes Docker.
- Arrêter : `Ctrl+C` puis `docker compose down` (ajouter `-v` pour effacer aussi les données).

## API Gateway (point d'entrée du client Web)

Toutes les requêtes du client passent par `http://localhost:8090` :

| Chemin | Service | Accès |
|---|---|---|
| `/api/auth/**` | auth-service | public |
| `/api/**` | rest-portail-service | jeton JWT |
| `/DossierPatientWS?wsdl` | soap-dossier-service | public (contrat) |
| `/DossierPatientWS` (POST SOAP) | soap-dossier-service | MEDECIN, ADMINISTRATEUR |
| `/graphql` (POST) | graphql-dashboard-service | MEDECIN, ADMINISTRATEUR |
| `/api/prises-en-charge/**` | orchestrateur-service | MEDECIN, ADMINISTRATEUR |
| `/api/urgences/**` | rest-portail-service | ADMINISTRATEUR (compte `orchestrateur`) |

Le service gRPC ne passe pas par la Gateway (HTTP/2) : les capteurs s'y connectent directement sur le port 9090.

La Gateway vérifie le jeton, ajoute l'en-tête `X-Utilisateur` (traçabilité SOAP, impossible à falsifier
par le client) et renvoie une réponse de repli 503 si un service est arrêté : JSON pour REST, auth et orchestrateur, SOAP Fault pour SOAP,
tableau `errors` pour GraphQL.
Le service REST appelle le service SOAP directement (réseau interne), sans passer par la Gateway.

## Service SOAP (JAX-WS, comme le TP SOAP2026)

- WSDL généré automatiquement : <http://localhost:8081/DossierPatientWS?wsdl>
- Opérations : `verifierDroitsCNAM`, `enregistrerActeMedical`, `emettreFeuilleDeSoins`, `changerStatutFeuille`,
  `consulterHistoriqueMedical`, `consulterActesPatient`, `comparerGaranties`, `consulterJournal`
- Test avec SoapUI à partir de l'URL du WSDL. L'en-tête HTTP `X-Utilisateur` indique l'utilisateur (traçabilité).

| Identifiant patient | Matricule | Cas |
|---|---|---|
| 100000000001 | 12345678/42 | droits ouverts |
| 100000000002 | 23456789/17 | DROITS_EXPIRES |
| 100000000003 | 34567890/05 | PLAFOND_DEPASSE |
| 100000000004 | 45678901/33 | PATIENT_NON_ELIGIBLE (suspendu) |

## Authentification

`POST http://localhost:8083/api/auth/login` avec `{"identifiant":"patient01","motDePasse":"Demo2026!"}`
→ renvoie un jeton à mettre dans l'en-tête `Authorization: Bearer <jeton>`.

Comptes : `patient01`, `patient02`, `patient03`, `medecin01`, `medecin02`, `admin01`, et le compte technique
`orchestrateur` (mot de passe `Demo2026!`).

## Service REST

Swagger UI : <http://localhost:8082/swagger-ui.html>

| Méthode | URL | Rôle |
|---|---|---|
| GET | `/api/creneaux?medecinId=&date=&statut=&page=&size=` | tous |
| POST | `/api/rendez-vous` `{"creneauId":1,"motif":"..."}` | PATIENT |
| GET | `/api/rendez-vous?date=&medecinId=&statut=&page=&size=` | tous (chacun voit les siens) |
| GET / PUT / DELETE | `/api/rendez-vous/{id}` | patient concerné, médecin, admin |
| PATCH | `/api/rendez-vous/{id}/statut` | MEDECIN, ADMINISTRATEUR |
| GET | `/api/rendez-vous/{id}/historique` | patient concerné, médecin, admin |
| GET / PUT | `/api/patients/me` · PATCH `/api/patients/me/coordonnees` | PATIENT |
| GET | `/api/patients/me/ordonnances` | PATIENT |
| GET / POST / DELETE | `/api/medecins/{id}/disponibilites` · POST `/api/medecins/{id}/creneaux` | MEDECIN, ADMINISTRATEUR |
| PATCH | `/api/creneaux/{id}?disponible=false` | MEDECIN, ADMINISTRATEUR |
| POST | `/api/ordonnances` | MEDECIN |
| GET | `/api/notifications` | tous |

Réservation : le portail appelle `verifierDroitsCNAM` (client généré par wsimport).
`201` CONFIRME · `422` refus d'assurance avec motifs · `409` créneau déjà pris ·
`202` EN_ATTENTE si le service SOAP ne répond pas (revérification automatique toutes les 2 minutes).

## Service GraphQL (comme le TP BookDetails)

- Schéma (SDL) : `graphql-dashboard-service/src/main/resources/graphql/schema.graphqls`
- GraphiQL : <http://localhost:8084/graphiql> (lancé depuis STS ; mettre `{"Authorization": "Bearer <jeton médecin>"}` dans l'onglet *Headers*)
- Via la Gateway : `POST http://localhost:8090/graphql` avec un jeton `medecin01` ou `admin01`.

```graphql
{ patient(id: "100000000001") {
    nom service niveauRisque
    constantes(dernieres: 2) { frequenceCardiaque saturationO2 date }
    alertes { type niveau message }
    traitements { medicament posologie }
    historiqueSoins(limit: 3, offset: 0) { date type }
} }
```

```graphql
{ patients(service: "Cardiologie", niveauRisque: ELEVE) { id prenom pathologie } }
```

```graphql
mutation { ajouterAlerte(alerte: {patientId: "100000000004", type: CHUTE, niveau: CRITIQUE, message: "Chute"}) { id date } }
```

## Service gRPC (comme le cours banqueService)

- Contrat : `grpc-telemetrie-service/src/main/resources/telemetrie.proto` (compilé par Maven *validate* / *package*)
- 4 modèles : `AnalyserMesure` (unaire), `SuivreAlertes` (streaming serveur), `EnvoyerLot` (streaming client),
  `Surveiller` (bidirectionnel).
- Seuils fictifs : FC > 120 ou < 40 → CRISE_CARDIAQUE ; SpO2 < 90 → DETRESSE_RESPIRATOIRE ; chute → CHUTE (CRITIQUE) ;
  température > 39 → FIEVRE (ATTENTION).
- Démonstration (serveur démarré) : lancer `client/CentraleSurveillance` puis `client/CapteurVirtuel`
  (*Run As → Java Application*). Test possible aussi avec Postman (*New → gRPC*, importer le `.proto`, `localhost:9090`).

## Orchestrateur (partie A)

Workflow de prise en charge automatisée d'une alerte médicale à domicile :

1. **gRPC** : l'orchestrateur s'abonne à `SuivreAlertes` (comme la centrale de surveillance) ;
2. **SOAP** : `verifierDroitsCNAM` (le matricule est lu dans le portail REST) ;
3. **REST** : alerte CRITIQUE → `POST /api/urgences/ambulances` ; alerte ATTENTION → `POST /api/urgences/rendez-vous`
   (premier créneau libre) ;
4. **GraphQL** : mutation `creerFicheUrgence` → fiche visible par le médecin (`fichesUrgence`, `Patient.fichesUrgence`).

Règle fictive : l'ambulance part même si l'assurance refuse (urgence vitale). Si un service est en panne, l'étape est
notée en erreur et le workflow continue (état `PARTIELLE`). Suivi : `GET /api/prises-en-charge` (via la Gateway).
L'orchestrateur se connecte avec le compte technique `orchestrateur` (rôle ADMINISTRATEUR).

Extensions sans modification du code existant : nouvelles classes `UrgenceController`, `UrgenceService`,
`DemandeAmbulance` dans le portail REST ; nouveau fichier `urgence.graphqls` (`extend type`) et `FicheUrgenceController`
dans le service GraphQL.

## Client Web (partie B)

Angular 22 (composants standalone, signaux), servi par nginx sur `http://localhost:4200`. nginx relaie `/api`,
`/graphql` et `/DossierPatientWS` vers la Gateway : le navigateur ne parle qu'à une seule adresse.

| Espace | Écrans | Services utilisés |
|---|---|---|
| Patient (`patient01`) | accueil, rendez-vous (réservation avec vérification d'assurance), ordonnances, profil | REST |
| Médecin (`medecin01`) | urgences (fiches de l'orchestrateur, actualisées toutes les 5 s), patients (filtres), dossier complet, droits assurance | GraphQL, SOAP, orchestrateur |
| Administrateur (`admin01`) | supervision du workflow, patients, journal de traçabilité, droits assurance | REST, SOAP, orchestrateur |

Palette Soft Wellness (dégradés de vert ; vert foncé `#2F5245` ajouté pour le contraste) ; le rouge est réservé aux
messages critiques. Le gRPC n'est pas appelé par le navigateur (il faudrait gRPC-Web) : les alertes arrivent à l'écran
par l'orchestrateur. Développement : `cd client-web; npm start` (proxy vers la Gateway, `http://localhost:4200`).

## Tests

`mvn test` depuis la racine (ou dans chaque service) : 47 tests (SOAP 7, auth 3, REST 12, Gateway 9, GraphQL 7, gRPC 3, orchestrateur 6),
plus 11 tests du client Web : `cd client-web; npm test`.
