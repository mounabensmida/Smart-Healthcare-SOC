import { HttpClient } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { PriseEnCharge } from '../models';

/**
 * Suivi des prises en charge de l'orchestrateur (partie A). Les alertes gRPC ne peuvent pas
 * arriver directement dans un navigateur : elles sont visibles ici, une fois traitées par l'orchestrateur.
 */
@Injectable({ providedIn: 'root' })
export class UrgenceService {
  private readonly http = inject(HttpClient);

  prisesEnCharge() {
    return this.http.get<PriseEnCharge[]>('/api/prises-en-charge');
  }
}
