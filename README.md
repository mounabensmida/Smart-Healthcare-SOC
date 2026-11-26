# Smart Healthcare — Plateforme d'Hôpital Connecté (phase 1 : SOAP + REST)

Projet Service Oriented Computing 2026-2027. Spring Boot 3.5, Java 17, Maven.

| Service | Technologie | Port | Contenu |
|---|---|---|---|
| `soap-dossier-service` | SOAP / JAX-WS | 8081 | Dossier patient et facturation assurance |
| `auth-service` | REST + JWT | 8083 | Connexion et émission des jetons |
| `rest-portail-service` | REST (Spring MVC) | 8082 | Portail patient et rendez-vous |
| `api-gateway` | Spring Cloud Gateway | 8090 | point d'entrée unique (8080 est pris par Oracle sur ce PC) |
| GraphQL, gRPC | — | — | phases suivantes |

## Lancer sans Docker

Spring Tools : *File → Import → Existing Maven Projects* → sélectionner ce dossier, puis démarrer les
trois applications depuis le Boot Dashboard (bases H2 en mémoire, aucune installation nécessaire).

## Lancer avec Docker

Prérequis : Docker Desktop démarré.

```bash
mvn package -DskipTests      # compile les 4 jars (à refaire après chaque modification du code)
docker compose up --build    # 3 bases PostgreSQL + 4 services
```

- Seule la Gateway est accessible : `http://localhost:8090` (les services et les bases sont sur le réseau interne).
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

La Gateway vérifie le jeton, ajoute l'en-tête `X-Utilisateur` (traçabilité SOAP, impossible à falsifier
par le client) et renvoie une réponse de repli 503 si un service est arrêté : JSON pour REST, SOAP Fault pour SOAP.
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

Comptes : `patient01`, `patient02`, `patient03`, `medecin01`, `medecin02`, `admin01` (mot de passe `Demo2026!`).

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

## Tests

`mvn test` depuis la racine (ou dans chaque service).
