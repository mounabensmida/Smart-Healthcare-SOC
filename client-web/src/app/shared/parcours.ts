import { Component, computed, input } from '@angular/core';
import { PriseEnCharge } from '../core/models';

interface Etape { texte: string; etat: 'ok' | 'ko' | 'neutre' }

/**
 * Parcours d'une alerte dans l'orchestrateur (partie A) : une étape par protocole.
 * L'étape en échec est en rouge ; la couleur est toujours accompagnée d'un libellé.
 */
@Component({
  selector: 'app-parcours',
  template: `
    <div class="parcours" aria-label="Parcours de l'alerte">
      @for (etape of etapes(); track etape.texte; let dernier = $last) {
        <span class="etape" [class.ko]="etape.etat === 'ko'" [class.neutre]="etape.etat === 'neutre'">{{ etape.texte }}</span>
        @if (!dernier) { <span class="fleche" aria-hidden="true">›</span> }
      }
    </div>
  `
})
export class Parcours {
  readonly pec = input.required<PriseEnCharge>();

  protected readonly etapes = computed<Etape[]>(() => {
    const p = this.pec();
    const droits: Etape = p.droits === 'ELIGIBLE'
      ? { texte: 'SOAP : droits éligibles', etat: 'ok' }
      : p.droits === 'REFUSE'
        ? { texte: 'SOAP : droits refusés', etat: 'ko' }
        : { texte: 'SOAP : non vérifiés', etat: 'ko' };
    const action: Etape = p.reference === 'ECHEC'
      ? { texte: 'REST : échec', etat: 'ko' }
      : { texte: `REST : ${p.action === 'AMBULANCE' ? 'ambulance' : 'rendez-vous'} ${p.reference}`, etat: 'ok' };
    const fiche: Etape = p.ficheId
      ? { texte: 'GraphQL : fiche publiée', etat: 'ok' }
      : { texte: 'GraphQL : non publiée', etat: 'ko' };
    return [{ texte: 'gRPC : alerte reçue', etat: 'ok' }, droits, action, fiche];
  });
}
