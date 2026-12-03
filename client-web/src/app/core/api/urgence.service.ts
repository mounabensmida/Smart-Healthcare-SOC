import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { EtatServices, PriseEnCharge } from '../models';

/**
 * Suivi des prises en charge de l'orchestrateur (partie A). Les alertes gRPC ne peuvent pas
 * arriver directement dans un navigateur : elles sont visibles ici, une fois traitées par l'orchestrateur.
 */
@Injectable({ providedIn: 'root' })
export class UrgenceService {
  private readonly http = inject(HttpClient);

  /** Prises en charge d'une journée (aujourd'hui si jour est absent ; format 2026-12-03). */
  prisesEnCharge(jour?: string) {
    return this.http.get<PriseEnCharge[]>('/api/prises-en-charge', { params: jour ? { jour } : {} });
  }

  /** Le médecin clôture une intervention en cours. */
  cloturer(id: number) {
    return this.http.patch<PriseEnCharge>(`/api/prises-en-charge/${id}/cloture`, {});
  }

  /** Disponibilité des services (écran d'exploitation de l'administrateur). */
  services() {
    return this.http.get<EtatServices>('/api/prises-en-charge/services');
  }
}
