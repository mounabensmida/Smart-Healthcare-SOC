import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DashboardService } from '../../core/api/dashboard.service';
import { UrgenceService } from '../../core/api/urgence.service';
import { libelle, messageErreur } from '../../core/erreurs';
import { EtatServices, PriseEnCharge } from '../../core/models';
import { duree, traceWorkflow } from '../../core/urgences';

/** Services surveillés, dans l'ordre du workflow. */
const SERVICES = [
  { cle: 'grpc', nom: 'Télémétrie', techno: 'gRPC' },
  { cle: 'orchestrateur', nom: 'Orchestrateur', techno: 'Spring' },
  { cle: 'soap', nom: 'Dossier patient', techno: 'SOAP' },
  { cle: 'rest', nom: 'Portail patient', techno: 'REST' },
  { cle: 'graphql', nom: 'Tableau de bord', techno: 'GraphQL' },
  { cle: 'auth', nom: 'Authentification', techno: 'JWT' }
];

/**
 * Supervision de l'orchestrateur (administrateur) : état des services, journal des prises en charge
 * d'une journée et, pour la ligne choisie, la trace détaillée des 4 étapes du workflow.
 */
@Component({
  selector: 'app-supervision',
  imports: [DatePipe, DecimalPipe, FormsModule],
  template: `
    <div class="page-titre">
      <div>
        <h1>Supervision du workflow</h1>
        <p class="sous-titre">Prises en charge automatiques des alertes · actualisation toutes les 5 secondes</p>
      </div>
      <div class="champ">
        <label for="jour">Journée</label>
        <input id="jour" type="date" [ngModel]="jour()" (ngModelChange)="changerJour($event)" [max]="aujourdhui">
      </div>
    </div>

    @if (erreur()) { <div class="message message-critique" role="alert">{{ erreur() }}</div> }

    <section class="services" aria-label="État des services">
      @for (s of services; track s.cle) {
        <div class="service" [class.hs]="etats()[s.cle] === false">
          <span class="point" [class.inconnu]="etats()[s.cle] === undefined"></span>
          <div>
            <div class="service-nom">{{ s.nom }}</div>
            <div class="service-techno">{{ s.techno }} · {{ etats()[s.cle] === undefined ? 'vérification' : etats()[s.cle] ? 'disponible' : 'indisponible' }}</div>
          </div>
        </div>
      }
    </section>

    <div class="indicateurs">
      <div class="indicateur" [class.critique]="critiques() > 0">
        <div class="libelle">Prises en charge</div><div class="valeur">{{ liste().length }}</div>
        @if (critiques() > 0) { <div class="detail-critique">dont {{ critiques() }} critique(s)</div> }
      </div>
      <div class="indicateur"><div class="libelle">Terminées</div><div class="valeur">{{ terminees() }}</div></div>
      <div class="indicateur" [class.critique]="partielles() > 0">
        <div class="libelle">Incomplètes (service indisponible)</div><div class="valeur">{{ partielles() }}</div>
      </div>
      <div class="indicateur"><div class="libelle">Rattachées à une intervention</div><div class="valeur">{{ rattachees() }}</div></div>
      <div class="indicateur">
        <div class="libelle">Durée moyenne du workflow</div>
        <div class="valeur">{{ dureeMoyenne() === null ? '-' : (dureeMoyenne()! | number: '1.0-0') + ' ms' }}</div>
      </div>
    </div>

    <div class="plan" [class.avec-trace]="selection()">
      <section class="carte defile">
        <table class="tableau">
          <thead><tr><th>N°</th><th>Reçue</th><th>Patient</th><th>Alerte</th><th>Action</th><th>Durée</th><th>État</th></tr></thead>
          <tbody>
            @for (p of liste(); track p.id) {
              <tr class="cliquable" [class.choisie]="selection()?.id === p.id" (click)="choisir(p)" tabindex="0"
                  (keydown.enter)="choisir(p)">
                <td class="mono">{{ p.id }}</td>
                <td class="mono">{{ p.dateReception | date: 'HH:mm:ss' }}</td>
                <td>{{ nom(p.identifiantPatient) }}</td>
                <td [class.texte-critique]="p.niveau === 'CRITIQUE'">
                  <span class="niveau" [class.critique]="p.niveau === 'CRITIQUE'"></span>{{ libelle(p.typeAlerte) }}
                </td>
                <td class="sous-titre">
                  @if (p.statutIntervention === 'RATTACHEE') { rattachée n° {{ p.interventionId }} }
                  @else { {{ libelle(p.action) }} }
                </td>
                <td class="mono">{{ duree(p) ?? '-' }}{{ duree(p) !== null ? ' ms' : '' }}</td>
                <td><span class="badge" [class.badge-ok]="p.etat === 'TERMINEE'" [class.badge-alerte]="p.etat === 'PARTIELLE'">{{ libelle(p.etat) }}</span></td>
              </tr>
            } @empty {
              <tr><td colspan="7" class="vide">Aucune prise en charge pour cette journée.</td></tr>
            }
          </tbody>
        </table>
      </section>

      @if (selection(); as p) {
        <aside class="carte trace" aria-label="Trace du workflow">
          <div class="carte-titre">
            <div>
              <h2>Trace du workflow</h2>
              <div class="sous-titre">Prise en charge n° {{ p.id }} · {{ p.dateReception | date: 'd MMM y, HH:mm:ss' }}</div>
            </div>
            <button class="btn btn-discret" type="button" (click)="selection.set(null)" aria-label="Fermer la trace">Fermer</button>
          </div>
          <ol class="etapes">
            @for (e of trace(); track e.titre; let n = $index) {
              <li [class]="e.etat">
                <span class="numero">{{ n + 1 }}</span>
                <div>
                  <div class="etape-titre">{{ e.titre }}</div>
                  <div class="etape-service">{{ e.service }} · <code>{{ e.operation }}</code></div>
                  <div class="etape-resultat">{{ e.resultat }}</div>
                </div>
              </li>
            }
          </ol>
          @if (p.erreurs) { <div class="message message-critique"><strong>Erreurs</strong>{{ p.erreurs }}</div> }
          <dl class="details">
            <dt>Patient</dt><dd>{{ nom(p.identifiantPatient) }} <span class="mono sous-titre">{{ p.identifiantPatient }}</span></dd>
            <dt>Référence</dt><dd class="mono">{{ p.reference }}</dd>
            <dt>Intervention</dt><dd>{{ libelle(p.statutIntervention ?? '') }}</dd>
            @if (p.dateCloture) { <dt>Clôture</dt><dd>{{ p.dateCloture | date: 'HH:mm:ss' }}</dd> }
          </dl>
        </aside>
      }
    </div>
  `,
  styles: `
    .services { display: grid; grid-template-columns: repeat(6, minmax(0, 1fr)); gap: 10px; margin-bottom: 16px; }
    .service { display: flex; align-items: center; gap: 10px; background: var(--blanc); border: 1px solid var(--bordure);
      border-radius: var(--rayon); padding: 10px 12px; }
    .service.hs { border-color: var(--rouge); background: var(--rouge-pale); }
    .point { width: 9px; height: 9px; border-radius: 50%; background: var(--sauge); flex: none; }
    .point.inconnu { background: var(--bordure); }
    .service.hs .point { background: var(--rouge); }
    .service-nom { font-weight: 600; font-size: 13px; color: var(--vert-fonce); }
    .service-techno { font-size: 11.5px; color: var(--texte-secondaire); }
    .service.hs .service-techno { color: var(--rouge-texte); }

    .indicateurs { display: grid; grid-template-columns: repeat(5, minmax(0, 1fr)); gap: 12px; margin-bottom: 18px; }
    .plan { display: grid; grid-template-columns: minmax(0, 1fr); gap: 16px; align-items: start; }
    .plan.avec-trace { grid-template-columns: minmax(0, 3fr) minmax(320px, 2fr); }
    .defile { overflow-x: auto; }
    tr.choisie td { background: var(--menthe-pale); }
    .niveau { display: inline-block; width: 7px; height: 7px; border-radius: 50%; background: var(--sauge-clair); margin-right: 8px; }
    .niveau.critique { background: var(--rouge); }
    .detail-critique { font-size: 12px; font-weight: 600; color: var(--rouge-texte); }
    .texte-critique { color: var(--rouge-texte); font-weight: 600; }

    .trace { position: sticky; top: 16px; animation: glisse 0.25s ease-out; }
    @keyframes glisse { from { opacity: 0; transform: translateX(12px); } to { opacity: 1; transform: none; } }
    .etapes { list-style: none; margin: 0 0 12px; padding: 0; }
    .etapes li { display: grid; grid-template-columns: 28px 1fr; gap: 10px; padding-bottom: 14px; position: relative; }
    .etapes li:not(:last-child)::after { content: ''; position: absolute; left: 13px; top: 28px; bottom: 2px; width: 2px; background: var(--bordure); }
    .numero { width: 28px; height: 28px; border-radius: 50%; display: grid; place-items: center; font-weight: 600; font-size: 12.5px;
      background: var(--menthe); color: var(--vert-fonce); }
    .ko .numero { background: var(--rouge); color: var(--blanc); }
    .neutre .numero { background: var(--menthe-pale); color: var(--texte-secondaire); }
    .etape-titre { font-weight: 600; color: var(--vert-fonce); }
    .etape-service { font-size: 12px; color: var(--texte-secondaire); }
    .etape-resultat { font-size: 13px; margin-top: 2px; }
    .ko .etape-resultat { color: var(--rouge-texte); font-weight: 500; }
    .details { display: grid; grid-template-columns: 100px 1fr; gap: 4px 10px; margin: 0; font-size: 13px;
      border-top: 1px solid var(--bordure); padding-top: 10px; }
    .details dt { color: var(--texte-secondaire); }
    .details dd { margin: 0; }

    @media (max-width: 1200px) { .services { grid-template-columns: repeat(3, 1fr); } .indicateurs { grid-template-columns: repeat(3, 1fr); } }
    @media (max-width: 1000px) { .plan.avec-trace { grid-template-columns: minmax(0, 1fr); } }
  `
})
export class Supervision implements OnInit {
  private readonly urgences = inject(UrgenceService);
  private readonly dashboard = inject(DashboardService);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly aujourdhui = new Date().toLocaleDateString('sv');   // format 2026-12-03
  protected readonly services = SERVICES;
  protected readonly liste = signal<PriseEnCharge[]>([]);
  protected readonly etats = signal<EtatServices>({});
  protected readonly noms = signal(new Map<string, string>());
  protected readonly jour = signal(this.aujourdhui);
  protected readonly selection = signal<PriseEnCharge | null>(null);
  protected readonly erreur = signal('');
  protected readonly libelle = libelle;
  protected readonly duree = duree;

  protected readonly terminees = computed(() => this.liste().filter(p => p.etat === 'TERMINEE').length);
  protected readonly partielles = computed(() => this.liste().filter(p => p.etat === 'PARTIELLE').length);
  protected readonly critiques = computed(() => this.liste().filter(p => p.niveau === 'CRITIQUE').length);
  protected readonly rattachees = computed(() => this.liste().filter(p => p.statutIntervention === 'RATTACHEE').length);
  protected readonly dureeMoyenne = computed(() => {
    const d = this.liste().map(duree).filter((x): x is number => x !== null);
    return d.length ? d.reduce((a, b) => a + b, 0) / d.length : null;
  });
  protected readonly trace = computed(() => {
    const p = this.selection();
    return p ? traceWorkflow(p) : [];
  });

  ngOnInit(): void {
    this.charger();
    this.verifierServices();
    this.dashboard.nomsPatients().subscribe({
      next: l => this.noms.set(new Map(l.map(p => [p.id, `${p.prenom} ${p.nom}`]))),
      error: () => { /* sans GraphQL on affiche l'identifiant */ }
    });
    const minuteries = [setInterval(() => this.charger(), 5000), setInterval(() => this.verifierServices(), 10000)];
    this.destroyRef.onDestroy(() => minuteries.forEach(clearInterval));
  }

  protected changerJour(jour: string): void {
    this.jour.set(jour || this.aujourdhui);
    this.selection.set(null);
    this.charger();
  }

  protected choisir(p: PriseEnCharge): void {
    this.selection.set(this.selection()?.id === p.id ? null : p);
  }

  protected nom(id: string): string {
    return this.noms().get(id) ?? id;
  }

  private charger(): void {
    this.urgences.prisesEnCharge(this.jour()).subscribe({
      next: l => {
        this.liste.set(l);
        this.erreur.set('');
        const choisie = this.selection();   // garde la trace ouverte à jour
        if (choisie) this.selection.set(l.find(p => p.id === choisie.id) ?? null);
      },
      error: e => this.erreur.set(messageErreur(e))
    });
  }

  private verifierServices(): void {
    this.urgences.services().subscribe({
      next: e => this.etats.set(e),
      error: () => this.etats.set(Object.fromEntries(SERVICES.map(s => [s.cle, false])))   // orchestrateur injoignable
    });
  }
}
