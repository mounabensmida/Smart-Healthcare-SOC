# Guide : lancer et tester Smart Healthcare sans ouvrir STS

Toutes les commandes se tapent dans **PowerShell**, depuis le dossier du projet :

```powershell
cd "C:\Users\Ce pc\Desktop\projet 3 eme\smart-healthcare"
```

Prérequis : **Docker Desktop démarré** (icône de la baleine en bas à droite).

Copier-coller **un bloc entier à la fois** dans PowerShell, puis appuyer sur Entrée.
Les blocs qui commencent par `@'` doivent être copiés jusqu'à la ligne `'@` comprise.

---

## Partie 1 : les tests automatiques (60 tests)

```powershell
mvn test
```

Résultat attendu à la fin :

```
soap-dossier-service ...... SUCCESS   (7 tests)
auth-service .............. SUCCESS   (3 tests)
rest-portail-service ...... SUCCESS   (13 tests)
api-gateway ............... SUCCESS   (9 tests)
graphql-dashboard-service . SUCCESS   (10 tests)
grpc-telemetrie-service ... SUCCESS   (4 tests)
orchestrateur-service ..... SUCCESS   (14 tests)
BUILD SUCCESS
```

Ces tests n'ont pas besoin de Docker. Ils vérifient la logique de chaque service : refus d'assurance,
double réservation (409), rôles, requêtes GraphQL, 4 modèles gRPC, etc.

---

## Partie 2 : lancer toute l'application (3 commandes)

```powershell
mvn package -DskipTests
```

```powershell
cd client-web; npm install; npm run build; cd ..
```

```powershell
docker compose up -d --build
```

- `mvn package` fabrique les 7 fichiers `.jar` ;
- `npm run build` compile le client Web (`npm install` seulement la première fois) ;
- `docker compose up -d` lance 5 bases PostgreSQL, 7 services et le client Web en arrière-plan.

Attendre environ **1 minute**, puis vérifier que les 13 lignes sont `Up` :

```powershell
docker compose ps
```

Arrêter à la fin : `docker compose down` (les données sont conservées).

---

## Partie 3 : tests manuels dans PowerShell

### 3.1 Se connecter (jetons JWT)

```powershell
$G = "http://localhost:8090"
$J = "application/json"
$corps = '{"identifiant":"patient01","motDePasse":"Demo2026!"}'
$tp = (Invoke-RestMethod -Method Post "$G/api/auth/login" -ContentType $J -Body $corps).token
$corps = '{"identifiant":"medecin01","motDePasse":"Demo2026!"}'
$tm = (Invoke-RestMethod -Method Post "$G/api/auth/login" -ContentType $J -Body $corps).token
$HP = @{ Authorization = "Bearer $tp" }
$HM = @{ Authorization = "Bearer $tm" }
```

Ces variables restent valables **1 heure** dans la même fenêtre PowerShell.

### 3.2 REST : créneaux et réservation

```powershell
$creneaux = Invoke-RestMethod "$G/api/creneaux?statut=DISPONIBLE&size=1" -Headers $HP
$libre = $creneaux.content[0].id
$rdv = @{ creneauId = $libre; motif = "Controle" } | ConvertTo-Json
Invoke-RestMethod -Method Post "$G/api/rendez-vous" -Headers $HP -ContentType $J -Body $rdv
```

Attendu : `statut : CONFIRME`, `statutAssurance : ELIGIBLE`, `montantRembourse : 28`
(le portail a appelé le service SOAP pour vérifier les droits).

Relancer **seulement la dernière ligne** (`Invoke-RestMethod -Method Post ...`) : erreur **409** (créneau déjà pris).

### 3.3 SOAP : vérifier les droits d'un assuré (via la Gateway, rôle médecin)

```powershell
$soap = @'
<S:Envelope xmlns:S="http://schemas.xmlsoap.org/soap/envelope/"
            xmlns:ns="http://ws.dossier.smarthealthcare.tn/">
  <S:Body>
    <ns:verifierDroitsCNAM>
      <identifiantPatient>100000000002</identifiantPatient>
      <matriculeAssure>23456789/17</matriculeAssure>
      <lettreCle>C</lettreCle>
      <coefficient>1</coefficient>
    </ns:verifierDroitsCNAM>
  </S:Body>
</S:Envelope>
'@
$p = @{ Method = "Post"; Uri = "$G/DossierPatientWS"; Headers = $HM }
(Invoke-WebRequest @p -ContentType "text/xml" -Body $soap -UseBasicParsing).Content
```

Attendu : `<eligible>false</eligible>` … `<motifs>DROITS_EXPIRES</motifs>`.

Le contrat WSDL est public : <http://localhost:8090/DossierPatientWS?wsdl> (à ouvrir dans le navigateur).

### 3.4 GraphQL : tableau de bord médical

D'abord, créer une petite fonction qui envoie une requête GraphQL (une seule fois par fenêtre) :

```powershell
function Send-GraphQL($requete, $entetes) {
    $corps = @{ query = $requete } | ConvertTo-Json
    $p = @{ Method = "Post"; Uri = "http://localhost:8090/graphql"; Headers = $entetes }
    $res = Invoke-WebRequest @p -ContentType "application/json" -Body $corps -UseBasicParsing
    $texte = [Text.Encoding]::UTF8.GetString($res.RawContentStream.ToArray())
    $texte | ConvertFrom-Json | ConvertTo-Json -Depth 6
}
```

**Dossier complet d'un patient en une seule requête :**

```powershell
Send-GraphQL @'
{ patient(id: "100000000001") {
    nom service niveauRisque
    constantes(dernieres: 2) { frequenceCardiaque saturationO2 }
    alertes { type niveau message }
    traitements { medicament }
} }
'@ $HM
```

**Filtrage dynamique** (attendu : 2 patients) :

```powershell
Send-GraphQL '{ patients(service: "Cardiologie", niveauRisque: ELEVE) { id prenom } }' $HM
```

**Mutation** (ajout d'une alerte) :

```powershell
Send-GraphQL @'
mutation { ajouterAlerte(alerte: {patientId: "100000000004",
    type: CHUTE, niveau: CRITIQUE, message: "Chute"}) { id type date } }
'@ $HM
```

**Sécurité** : la même requête avec le jeton patient donne une erreur **403** :

```powershell
Send-GraphQL '{ patients { id } }' $HP
```

### 3.5 gRPC : capteur IoT et centrale de surveillance

Ouvrir **deux** fenêtres PowerShell dans le dossier du projet.

**Fenêtre 1 : la centrale** (streaming serveur, elle attend les alertes) :

```powershell
$jar = "grpc-telemetrie-service\target\grpc-telemetrie-service-1.0.0.jar"
$L = "org.springframework.boot.loader.launch.PropertiesLauncher"
java -cp $jar "-Dloader.main=tn.smarthealthcare.telemetrie.client.CentraleSurveillance" $L
```

**Fenêtre 2 : le capteur** (bidirectionnel, une mesure par seconde pendant 12 secondes) :

```powershell
$jar = "grpc-telemetrie-service\target\grpc-telemetrie-service-1.0.0.jar"
$L = "org.springframework.boot.loader.launch.PropertiesLauncher"
java -cp $jar "-Dloader.main=tn.smarthealthcare.telemetrie.client.CapteurVirtuel" $L
```

Attendu :

- fenêtre 2 : une réponse pour chaque mesure (`NORMAL`, puis `CRISE_CARDIAQUE`, `DETRESSE_RESPIRATOIRE`, `CHUTE`) puis `Fin.` ;
- fenêtre 1 : **uniquement les 3 alertes critiques**, au moment où elles arrivent.

Appuyer sur **Entrée** pour fermer chaque client.

### 3.6 Repli de la Gateway (service arrêté)

```powershell
docker compose stop auth-service
```

```powershell
Invoke-RestMethod -Method Post "$G/api/auth/login" -ContentType $J -Body $corps
```

Attendu : erreur **503** « Le service d'authentification est momentanément indisponible »
(réponse de repli de la Gateway, au lieu d'une erreur technique). Redémarrer ensuite le service :

```powershell
docker compose start auth-service
```

### 3.7 Orchestrateur (partie A) : alerte gRPC → SOAP → REST → GraphQL

Dans une **2ᵉ fenêtre**, lancer le capteur pour le patient fictif 100000000002 (droits expirés) :

```powershell
$jar = "grpc-telemetrie-service\target\grpc-telemetrie-service-1.0.0.jar"
$L = "org.springframework.boot.loader.launch.PropertiesLauncher"
$C = "-Dloader.main=tn.smarthealthcare.telemetrie.client.CapteurVirtuel"
java -cp $jar $C $L 100000000002
```

Après « Fin. », dans la **1ʳᵉ fenêtre** (bloc 3.1 déjà fait), le suivi des prises en charge :

```powershell
$pec = Invoke-RestMethod "$G/api/prises-en-charge" -Headers $HM
$pec | ForEach-Object { $_ } | Format-Table id, typeAlerte, droits, reference, etat
```

Attendu : 3 lignes `AMBULANCE-n`, droits `REFUSE` (l'ambulance part quand même), état `TERMINEE`.
La fiche d'urgence sur le tableau de bord du médecin (fonction `Send-GraphQL` du 3.4) :

```powershell
Send-GraphQL '{ fichesUrgence(recentes: 3) { patient { prenom } type droits reference } }' $HM
```

### 3.8 Client Web (partie B)

Ouvrir **http://localhost:4200** dans le navigateur, puis se connecter avec un compte de démonstration
(mot de passe `Demo2026!`) :

| Compte | À vérifier |
|---|---|
| `patient01` | Rendez-vous → Réserver un créneau : « Rendez-vous confirmé, 28 DT seront remboursés » |
| `medecin01` | Urgences : les 20 patients du mur de surveillance bougent toutes les 3 s ; un incident simulé (environ toutes les 4 min) ou le capteur du 3.7 fait apparaître une intervention avec le suivi de l'ambulance ; bouton Clôturer ; clic sur un patient → dossier façon moniteur (ECG simulé, courbes) ; Patients → filtre Cardiologie + risque élevé : 7 patients ; Droits assurance → assuré 02 : refus, droits expirés |
| `admin01` | Supervision : état des 6 services, prises en charge du jour, clic sur une ligne → trace des 4 étapes (gRPC → SOAP → REST → GraphQL) ; Journal : opérations SOAP avec leur auteur |

Tests du client Web (sans Docker) :

```powershell
cd client-web; npm test; cd ..
```

Attendu : `Tests  14 passed`.

---

## Partie 4 (facultatif) : les mêmes tests avec Postman

| Test | Méthode et URL | Body / réglages |
|---|---|---|
| Login | POST `http://localhost:8090/api/auth/login` | raw JSON `{"identifiant":"medecin01","motDePasse":"Demo2026!"}` |
| GraphQL | POST `http://localhost:8090/graphql` | Authorization → Bearer Token ; Body → **GraphQL** → coller la requête |
| gRPC | New → **gRPC** → `localhost:9090` | Service definition → importer `grpc-telemetrie-service/src/main/resources/telemetrie.proto` → choisir `AnalyserMesure` → message `{"identifiant_patient":"100000000001","frequence_cardiaque":135,"saturation_o2":97,"temperature":36.8}` |

---

## En cas de problème

| Symptôme | Cause et solution |
|---|---|
| `docker compose` : erreur de connexion | Docker Desktop n'est pas démarré |
| 401 | jeton absent ou expiré (1 h) : refaire l'étape 3.1 |
| 403 | mauvais rôle (ex. un patient sur `/graphql`) : c'est le comportement attendu |
| 503 juste après le démarrage | les services démarrent encore : attendre 30 s |
| `UNAVAILABLE` côté gRPC | le conteneur `grpc-telemetrie-service` n'est pas démarré (`docker compose ps`) |
| Port 8082 / 9090 déjà utilisé | un service tourne aussi dans STS : l'arrêter (Docker ou STS, pas les deux) |
| La console affiche `>>` et attend | un bloc `@' ... '@` n'a pas été copié jusqu'au bout : appuyer sur Ctrl+C et recopier le bloc entier |
