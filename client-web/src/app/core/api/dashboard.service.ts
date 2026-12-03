import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, map } from 'rxjs';
import { PatientDossier } from '../models';

interface ReponseGraphQL<T> {
  data: T;
  errors?: { message: string }[];
}

/**
 * Service GraphQL « Tableau de bord médical ». Une requête GraphQL est un simple POST /graphql
 * avec la requête et ses variables : le client choisit exactement les champs qu'il reçoit.
 */
@Injectable({ providedIn: 'root' })
export class DashboardService {
  private readonly http = inject(HttpClient);

  requete<T>(query: string, variables: Record<string, unknown> = {}): Observable<T> {
    return this.http.post<ReponseGraphQL<T>>('/graphql', { query, variables }).pipe(
      map(reponse => {
        if (reponse.errors?.length) {   // GraphQL répond 200 même en cas d'erreur
          throw new Error(reponse.errors[0].message);
        }
        return reponse.data;
      })
    );
  }

  /** Filtrage dynamique : chaque critère est facultatif. */
  patients(service: string | null, pathologie: string | null, niveauRisque: string | null) {
    return this.requete<{ patients: PatientDossier[] }>(
      `query($service: String, $pathologie: String, $niveauRisque: NiveauRisque) {
         patients(service: $service, pathologie: $pathologie, niveauRisque: $niveauRisque) {
           id nom prenom service pathologie niveauRisque
         }
       }`,
      { service, pathologie, niveauRisque }
    ).pipe(map(d => d.patients));
  }

  /** Dossier complet en une seule requête (profil, constantes, alertes, traitements, soins, fiches d'urgence). */
  dossier(id: string, offsetSoins = 0) {
    return this.requete<{ patient: PatientDossier | null }>(
      `query($id: ID!, $offset: Int) {
         patient(id: $id) {
           id nom prenom service pathologie niveauRisque
           constantes(dernieres: 8) { frequenceCardiaque saturationO2 temperature date }
           alertes(recentes: 5) { type niveau message date }
           traitements { medicament posologie }
           historiqueSoins(limit: 4, offset: $offset) { date type description }
           fichesUrgence { type droits action reference date }
         }
       }`,
      { id, offset: offsetSoins }
    ).pipe(map(d => d.patient));
  }

  /** Historique des soins seul, par morceaux : on ne recharge pas tout le dossier. */
  historiqueSoins(id: string, offset: number) {
    return this.requete<{ patient: PatientDossier }>(
      `query($id: ID!, $offset: Int) { patient(id: $id) { historiqueSoins(limit: 4, offset: $offset) { date type description } } }`,
      { id, offset }
    ).pipe(map(d => d.patient.historiqueSoins ?? []));
  }

  /** Nom des patients, pour afficher les fiches d'urgence. */
  nomsPatients() {
    return this.requete<{ patients: { id: string; nom: string; prenom: string }[] }>(
      '{ patients { id nom prenom } }'
    ).pipe(map(d => d.patients));
  }
}
