import { DatePipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { UrgenceService } from '../../core/api/urgence.service';
import { libelle, messageErreur } from '../../core/erreurs';
import { PriseEnCharge } from '../../core/models';
import { Parcours } from '../../shared/parcours';

/** Supervision de l'orchestrateur : chaque alerte, l'état de ses 4 étapes et les erreurs éventuelles. */
@Component({
  selector: 'app-supervision',
  imports: [DatePipe, Parcours],
  template: `
    <div class="page-titre">
      <div>
        <h1>Supervision</h1>
        <p class="sous-titre">Workflow de l'orchestrateur : gRPC, SOAP, REST puis GraphQL. Actualisation toutes les 5 secondes.</p>
      </div>
    </div>

    @if (erreur()) { <div class="message message-critique" role="alert">{{ erreur() }}</div> }

    <div class="grille" style="margin-bottom: 20px;">
      <div class="indicateur"><div class="libelle">Prises en charge</div><div class="valeur">{{ liste().length }}</div></div>
      <div class="indicateur"><div class="libelle">Terminées</div><div class="valeur">{{ terminees() }}</div></div>
      <div class="indicateur" [class.critique]="partielles() > 0">
        <div class="libelle">Incomplètes (service en panne)</div><div class="valeur">{{ partielles() }}</div>
      </div>
    </div>

    <section class="carte">
      <table class="tableau">
        <thead><tr><th>N°</th><th>Reçue</th><th>Patient</th><th>Alerte</th><th>Parcours</th><th>État</th></tr></thead>
        <tbody>
          @for (p of liste(); track p.id) {
            <tr>
              <td>{{ p.id }}</td>
              <td>{{ p.dateReception | date: 'd MMM, HH:mm:ss' }}</td>
              <td class="mono">{{ p.identifiantPatient }}</td>
              <td>{{ libelle(p.typeAlerte) }}</td>
              <td>
                <app-parcours [pec]="p" />
                @if (p.erreurs) { <div class="erreur-etape">{{ p.erreurs }}</div> }
              </td>
              <td><span class="badge" [class.badge-ok]="p.etat === 'TERMINEE'" [class.badge-alerte]="p.etat === 'PARTIELLE'">{{ libelle(p.etat) }}</span></td>
            </tr>
          } @empty {
            <tr><td colspan="6" class="vide">Aucune prise en charge pour le moment.</td></tr>
          }
        </tbody>
      </table>
    </section>
  `,
  styles: `
    .erreur-etape { color: var(--rouge-texte); font-size: 12.5px; margin-top: 4px; }
    td app-parcours ::ng-deep .parcours { margin-top: 0; }
  `
})
export class Supervision implements OnInit {
  private readonly urgences = inject(UrgenceService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly liste = signal<PriseEnCharge[]>([]);
  protected readonly erreur = signal('');
  protected readonly libelle = libelle;
  protected readonly terminees = computed(() => this.liste().filter(p => p.etat === 'TERMINEE').length);
  protected readonly partielles = computed(() => this.liste().filter(p => p.etat === 'PARTIELLE').length);

  ngOnInit(): void {
    this.charger();
    const minuterie = setInterval(() => this.charger(), 5000);
    this.destroyRef.onDestroy(() => clearInterval(minuterie));
  }

  private charger(): void {
    this.urgences.prisesEnCharge().subscribe({
      next: l => {
        this.liste.set(l);
        this.erreur.set('');
      },
      error: e => this.erreur.set(messageErreur(e))
    });
  }
}
