import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Creneau, Medecin, Notification, Ordonnance, Page, Patient, RendezVous } from '../models';

/** Service REST « Portail patient et rendez-vous » (via la Gateway : /api/**). */
@Injectable({ providedIn: 'root' })
export class PortailService {
  private readonly http = inject(HttpClient);

  monProfil() {
    return this.http.get<Patient>('/api/patients/me');
  }

  modifierCoordonnees(coordonnees: Pick<Patient, 'email' | 'telephone' | 'adresse'>) {
    return this.http.patch<Patient>('/api/patients/me/coordonnees', coordonnees);
  }

  mesOrdonnances() {
    return this.http.get<Page<Ordonnance>>('/api/patients/me/ordonnances', { params: { size: 20 } });
  }

  medecins() {
    return this.http.get<Medecin[]>('/api/medecins');
  }

  /** Créneaux disponibles, à partir d'aujourd'hui ou à une date donnée (AAAA-MM-JJ). */
  creneauxDisponibles(date?: string) {
    let params = new HttpParams().set('statut', 'DISPONIBLE').set('size', 12);
    if (date) {
      params = params.set('date', date);
    }
    return this.http.get<Page<Creneau>>('/api/creneaux', { params });
  }

  mesRendezVous() {
    return this.http.get<Page<RendezVous>>('/api/rendez-vous', { params: { size: 50 } });
  }

  /** 201 CONFIRME, 202 EN_ATTENTE (assurance vérifiée plus tard), 422 refus d'assurance, 409 créneau pris. */
  reserver(creneauId: number, motif: string) {
    return this.http.post<RendezVous>('/api/rendez-vous', { creneauId, motif });
  }

  annuler(id: number) {
    return this.http.delete<RendezVous>(`/api/rendez-vous/${id}`);
  }

  notifications() {
    return this.http.get<Notification[]>('/api/notifications');
  }

  /** Liste des patients (administrateur). */
  patients() {
    return this.http.get<Page<Patient>>('/api/patients', { params: { size: 100 } });
  }
}
