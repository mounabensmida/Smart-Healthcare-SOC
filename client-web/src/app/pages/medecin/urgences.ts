import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { DashboardService } from '../../core/api/dashboard.service';
import { UrgenceService } from '../../core/api/urgence.service';
import { libelle, messageErreur } from '../../core/erreurs';
import { PriseEnCharge } from '../../core/models';
import { Parcours } from '../../shared/parcours';

@Component({
  selector: 'app-urgences',
  imports: [DatePipe, DecimalPipe, RouterLink, Parcours],
  template: `
    <div class="page-titre">
      <div>
        <h1>Urgences</h1>
        <p class="sous-titre">Alertes des capteurs à domicile, traitées par l'orchestrateur. Actualisation toutes les 5 secondes.</p>
      </div>
      <span class="sous-titre">Mise à jour {{ derniereMaj() | date: 'HH:mm:ss' }}</span>
    </div>

    @if (erreur()) { <div class="message message-critique" role="alert">{{ erreur() }}</div> }

    <div class="grille" style="margin-bottom: 20px;">
      <div class="indicateur critique"><div class="libelle">Alertes critiques</div><div class="valeur">{{ critiques() }}</div></div>
      <div class="indicateur"><div class="libelle">Ambulances envoyées</div><div class="valeur">{{ ambulances() }}</div></div>
      <div class="indicateur"><div class="libelle">Droits refusés</div><div class="valeur">{{ refus() }}</div></div>
      <div class="indicateur"><div class="libelle">Traitements incomplets</div><div class="valeur">{{ partielles() }}</div></div>
    </div>

    @for (p of prisesEnCharge(); track p.id) {
      <article class="fiche" [class.critique]="p.niveau === 'CRITIQUE'">
        <div class="ligne">
          <strong>{{ nom(p.identifiantPatient) }}</strong>
          <span class="sous-titre">· {{ libelle(p.typeAlerte) }} · {{ p.message }}</span>
          <span class="espace"></span>
          <span class="sous-titre">{{ p.dateReception | date: 'd MMM, HH:mm:ss' }}</span>
          <span class="badge" [class.badge-critique]="p.niveau === 'CRITIQUE'">{{ libelle(p.niveau) }}</span>
        </div>
        <app-parcours [pec]="p" />
        <div class="ligne details">
          @if (p.droits === 'REFUSE') {
            <span class="refus">Assurance : {{ motifs(p.motifsRefus) }}. Intervention maintenue (urgence vitale).</span>
          } @else if (p.droits === 'ELIGIBLE') {
            <span class="sous-titre">Assurance : prise en charge de {{ p.montantRembourse | number: '1.0-2' }} DT.</span>
          }
          @if (p.erreurs) { <span class="refus">{{ resume(p) }}</span> }
          <span class="espace"></span>
          <a class="btn" [routerLink]="['/medecin/patients', p.identifiantPatient]">Ouvrir le dossier</a>
        </div>
      </article>
    } @empty {
      <div class="carte"><p class="vide">Aucune alerte reçue. Lancez le capteur virtuel pour simuler une alerte.</p></div>
    }
  `,
  styles: `
    .details { margin-top: 10px; font-size: 13px; }
    .refus { color: var(--rouge-texte); font-weight: 500; }
  `
})
export class Urgences implements OnInit {
  private readonly urgences = inject(UrgenceService);
  private readonly dashboard = inject(DashboardService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly prisesEnCharge = signal<PriseEnCharge[]>([]);
  protected readonly noms = signal<Record<string, string>>({});
  protected readonly erreur = signal('');
  protected readonly derniereMaj = signal(new Date());
  protected readonly libelle = libelle;

  protected readonly critiques = computed(() => this.prisesEnCharge().filter(p => p.niveau === 'CRITIQUE').length);
  protected readonly ambulances = computed(() =>
    this.prisesEnCharge().filter(p => p.action === 'AMBULANCE' && p.reference !== 'ECHEC').length);
  protected readonly refus = computed(() => this.prisesEnCharge().filter(p => p.droits === 'REFUSE').length);
  protected readonly partielles = computed(() => this.prisesEnCharge().filter(p => p.etat === 'PARTIELLE').length);

  ngOnInit(): void {
    this.dashboard.nomsPatients().subscribe({
      next: liste => this.noms.set(Object.fromEntries(liste.map(p => [p.id, `${p.prenom} ${p.nom}`]))),
      error: () => undefined   // les noms sont un confort : l'identifiant reste affiché
    });
    this.charger();
    const minuterie = setInterval(() => this.charger(), 5000);
    this.destroyRef.onDestroy(() => clearInterval(minuterie));
  }

  private charger(): void {
    this.urgences.prisesEnCharge().subscribe({
      next: liste => {
        this.prisesEnCharge.set(liste);
        this.erreur.set('');
        this.derniereMaj.set(new Date());
      },
      error: e => this.erreur.set(messageErreur(e))
    });
  }

  protected nom(identifiant: string): string {
    return this.noms()[identifiant] ?? `Patient ${identifiant}`;
  }

  /** Phrase claire pour le médecin ; le détail technique reste dans l'écran Supervision (administrateur). */
  protected resume(p: PriseEnCharge): string {
    const indisponibles = [
      p.erreurs.includes('(SOAP)') ? "l'assurance (droits non vérifiés)" : '',
      p.erreurs.includes('(REST)') ? "le portail (action non déclenchée)" : '',
      p.erreurs.includes('(GraphQL)') ? 'le tableau de bord (fiche non publiée)' : ''
    ].filter(t => t);
    return indisponibles.length
      ? `Service indisponible au moment de l'alerte : ${indisponibles.join(', ')}.`
      : "Traitement incomplet : voir l'écran Supervision.";
  }

  protected motifs(codes: string): string {
    return codes ? codes.split(',').map(libelle).join(', ') : 'refus';
  }
}
