import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, signal } from '@angular/core';
import { Router, RouterLink } from '@angular/router';
import { DashboardService } from '../../core/api/dashboard.service';
import { UrgenceService } from '../../core/api/urgence.service';
import { libelle, messageErreur } from '../../core/erreurs';
import { PriseEnCharge, Surveillance } from '../../core/models';
import { couverture, duree, estActive, ilYA, interventions, suiviAmbulance } from '../../core/urgences';
import { Sparkline } from '../../shared/sparkline';

type Filtre = 'tous' | 'risque' | 'intervention';

/**
 * Régulation des urgences du jour (vue du médecin) : file des interventions et mur de surveillance
 * des patients suivis à domicile, actualisés en continu.
 */
@Component({
  selector: 'app-urgences',
  imports: [DatePipe, DecimalPipe, RouterLink, Sparkline],
  template: `
    <header class="entete">
      <div>
        <h1>Régulation des urgences</h1>
        <p class="sous-titre">{{ maintenant() | date: 'EEEE d MMMM y' }} · interventions du jour</p>
      </div>
      <div class="etat-direct">
        <span class="voyant" [class.hors-ligne]="!fluxEnLigne()"></span>
        <div>
          <div class="etat-titre">{{ fluxEnLigne() ? 'Capteurs en ligne' : 'Flux capteurs interrompu' }}</div>
          <div class="sous-titre">{{ capteursActifs() }} / {{ surveillance().length }} patients transmettent</div>
        </div>
        <div class="horloge mono">{{ maintenant() | date: 'HH:mm:ss' }}</div>
      </div>
    </header>

    @if (erreur()) { <div class="message message-critique" role="alert">{{ erreur() }}</div> }

    <div class="indicateurs">
      <div class="indicateur" [class.critique]="enCours().length > 0">
        <div class="libelle">Interventions en cours</div><div class="valeur">{{ enCours().length }}</div>
      </div>
      <div class="indicateur" [class.critique]="critiques() > 0">
        <div class="libelle">Alertes reçues aujourd'hui</div>
        <div class="valeur">{{ prises().length }}</div>
        @if (critiques() > 0) { <div class="detail-critique">dont {{ critiques() }} critique(s)</div> }
      </div>
      <div class="indicateur"><div class="libelle">Patients sous surveillance</div><div class="valeur">{{ surveillance().length }}</div></div>
      <div class="indicateur">
        <div class="libelle">Délai moyen de déclenchement</div>
        <div class="valeur">{{ delaiMoyen() === null ? '-' : (delaiMoyen()! / 1000 | number: '1.1-1') + ' s' }}</div>
      </div>
    </div>

    <div class="plan">
      <!-- ------------------------------------------------------------- file des interventions -->
      <section>
        <div class="titre-section">
          <h2>File des interventions</h2>
          <span class="sous-titre">{{ enCours().length }} en cours · {{ cloturees().length }} clôturée(s)</span>
        </div>

        @for (i of enCours(); track i.pec.id) {
          <article class="intervention" [class.critique]="i.pec.niveau === 'CRITIQUE'">
            <div class="ligne-haut">
              <div>
                <a class="patient" [routerLink]="['/medecin/patients', i.pec.identifiantPatient]">{{ nom(i.pec.identifiantPatient) }}</a>
                <span class="sous-titre"> · {{ details(i.pec.identifiantPatient) }}</span>
              </div>
              <div class="temps">
                <span class="mono">{{ i.pec.dateReception | date: 'HH:mm' }}</span>
                <span class="sous-titre">{{ ilYA(i.pec.dateReception) }}</span>
              </div>
            </div>
            <div class="motif">
              <span class="badge" [class.badge-critique]="i.pec.niveau === 'CRITIQUE'">{{ libelle(i.pec.niveau) }}</span>
              <strong>{{ libelle(i.pec.typeAlerte) }}</strong>
              <span class="sous-titre">{{ i.pec.message }}</span>
              @if (i.associees.length) {
                <span class="associees">+ {{ i.associees.length }} alerte(s) associée(s)</span>
              }
            </div>

            @if (i.pec.action === 'AMBULANCE') {
              <ol class="suivi" [attr.aria-label]="'Suivi de l’ambulance : ' + libelle(i.pec.statutIntervention)">
                @for (e of suivi(i.pec).etapes; track e; let n = $index) {
                  <li [class.fait]="n <= suivi(i.pec).atteinte" [class.courant]="n === suivi(i.pec).atteinte">{{ e }}</li>
                }
              </ol>
            } @else {
              <div class="rdv">Rendez-vous d'urgence programmé · {{ i.pec.reference }}</div>
            }

            <div class="ligne-bas">
              <span class="sous-titre mono">{{ i.pec.reference }}</span>
              @if (couverture(i.pec)) { <span class="sous-titre">· {{ couverture(i.pec) }}</span> }
              <span class="espace"></span>
              <a class="btn btn-discret" [routerLink]="['/medecin/patients', i.pec.identifiantPatient]">Dossier</a>
              <button class="btn" type="button" (click)="cloturer(i.pec)" [disabled]="enCloture() === i.pec.id">Clôturer</button>
            </div>
          </article>
        } @empty {
          <div class="carte calme">
            <strong>Aucune intervention en cours.</strong>
            <p class="sous-titre">Les alertes des capteurs déclenchent automatiquement une ambulance ou un rendez-vous d'urgence.</p>
          </div>
        }

        @for (i of echecs(); track i.pec.id) {
          <div class="message message-critique" role="alert">
            <strong>{{ nom(i.pec.identifiantPatient) }} : {{ libelle(i.pec.typeAlerte).toLowerCase() }} à {{ i.pec.dateReception | date: 'HH:mm' }}</strong>
            Déclenchement automatique impossible. Contacter le SAMU (190).
          </div>
        }

        @if (cloturees().length) {
          <details class="historique">
            <summary>Interventions clôturées aujourd'hui ({{ cloturees().length }})</summary>
            <table class="tableau">
              <tbody>
                @for (i of cloturees(); track i.pec.id) {
                  <tr>
                    <td class="mono">{{ i.pec.dateReception | date: 'HH:mm' }}</td>
                    <td><a [routerLink]="['/medecin/patients', i.pec.identifiantPatient]">{{ nom(i.pec.identifiantPatient) }}</a></td>
                    <td><span class="badge" [class.badge-critique]="i.pec.niveau === 'CRITIQUE'">{{ libelle(i.pec.niveau) }}</span></td>
                    <td [class.texte-critique]="i.pec.niveau === 'CRITIQUE'">{{ libelle(i.pec.typeAlerte) }}
                      @if (i.associees.length) { <span class="sous-titre">(+{{ i.associees.length }})</span> }</td>
                    <td class="sous-titre mono">{{ i.pec.reference }}</td>
                    <td class="sous-titre">{{ i.pec.action === 'AMBULANCE' ? 'clôturée à ' + (i.pec.dateCloture | date: 'HH:mm') : 'rendez-vous' }}</td>
                  </tr>
                }
              </tbody>
            </table>
          </details>
        }
      </section>

      <!-- ------------------------------------------------------------- mur de surveillance -->
      <section>
        <div class="titre-section">
          <h2>Surveillance à domicile</h2>
          <div class="filtres" role="group" aria-label="Filtrer les patients">
            <button type="button" [class.actif]="filtre() === 'tous'" (click)="filtre.set('tous')">Tous</button>
            <button type="button" [class.actif]="filtre() === 'risque'" (click)="filtre.set('risque')">Risque élevé</button>
            <button type="button" [class.actif]="filtre() === 'intervention'" (click)="filtre.set('intervention')">En intervention</button>
          </div>
        </div>
        <div class="mur">
          @for (s of tuiles(); track s.patient.id) {
            <button type="button" class="tuile" [class.alerte]="horsNorme(s)" [class.en-intervention]="enIntervention(s.patient.id)"
                    (click)="ouvrir(s.patient.id)">
              <div class="tuile-haut">
                <span class="tuile-nom">{{ s.patient.prenom }} {{ s.patient.nom }}</span>
                @if (enIntervention(s.patient.id)) { <span class="puce">Intervention</span> }
              </div>
              <div class="sous-titre petit">{{ s.patient.profil?.age }} ans · {{ s.patient.service }}</div>
              <div class="valeurs">
                <div>
                  <span class="grand" [class.anormal]="fcAnormale(s)">{{ s.derniere?.frequenceCardiaque ?? '-' }}</span>
                  <span class="unite">bpm</span>
                </div>
                <div>
                  <span class="moyen" [class.anormal]="(s.derniere?.saturationO2 ?? 100) < 90">{{ s.derniere?.saturationO2 ?? '-' }}</span>
                  <span class="unite">% SpO2</span>
                </div>
              </div>
              <app-sparkline class="courbe" [valeurs]="s.frequences" [alerte]="horsNorme(s)"
                             [libelle]="'Fréquence cardiaque récente de ' + s.patient.prenom" />
            </button>
          } @empty {
            <p class="vide">En attente des données des capteurs.</p>
          }
        </div>
      </section>
    </div>

  `,
  styles: `
    .entete { display: flex; justify-content: space-between; align-items: flex-end; gap: 16px; margin-bottom: 18px; flex-wrap: wrap; }
    .etat-direct { display: flex; align-items: center; gap: 12px; background: var(--blanc); border: 1px solid var(--bordure);
      border-radius: var(--rayon); padding: 8px 14px; }
    .etat-titre { font-weight: 600; color: var(--vert-fonce); font-size: 13px; }
    .etat-direct .sous-titre { font-size: 12px; }
    .horloge { font-size: 20px; font-weight: 600; color: var(--vert-fonce); padding-left: 12px; border-left: 1px solid var(--bordure); }
    .voyant { width: 10px; height: 10px; border-radius: 50%; background: var(--sauge); box-shadow: 0 0 0 0 rgba(91, 142, 125, 0.6);
      animation: direct 1.8s infinite; }
    .voyant.hors-ligne { background: var(--rouge); animation: none; }
    @keyframes direct { 0% { box-shadow: 0 0 0 0 rgba(91, 142, 125, 0.55); } 70% { box-shadow: 0 0 0 9px rgba(91, 142, 125, 0); }
      100% { box-shadow: 0 0 0 0 rgba(91, 142, 125, 0); } }

    .indicateurs { display: grid; gap: 14px; grid-template-columns: repeat(4, minmax(0, 1fr)); margin-bottom: 22px; }
    .plan { display: grid; gap: 22px; grid-template-columns: minmax(0, 7fr) minmax(0, 5fr); align-items: start; }
    .titre-section { display: flex; justify-content: space-between; align-items: baseline; gap: 8px; margin-bottom: 10px; flex-wrap: wrap; }

    .intervention { background: var(--blanc); border: 1px solid var(--bordure); border-left: 4px solid var(--sauge);
      border-radius: var(--rayon); padding: 14px 16px; margin-bottom: 12px; animation: entree 0.35s ease-out; }
    .intervention.critique { border-color: #f3b9bf; border-left: 6px solid var(--rouge);
      background: linear-gradient(90deg, var(--rouge-pale), var(--blanc) 55%); }
    .intervention.critique .patient, .intervention.critique .motif strong { color: var(--rouge-texte); }
    .detail-critique { font-size: 12px; font-weight: 600; color: var(--rouge-texte); }
    .texte-critique { color: var(--rouge-texte); font-weight: 600; }
    @keyframes entree { from { opacity: 0; transform: translateY(-6px); } to { opacity: 1; transform: none; } }
    .ligne-haut { display: flex; justify-content: space-between; gap: 12px; }
    .patient { font-weight: 600; font-size: 15px; color: var(--vert-fonce); }
    .temps { text-align: right; display: flex; flex-direction: column; font-size: 12.5px; }
    .temps .mono { font-size: 14px; font-weight: 600; color: var(--vert-fonce); }
    .motif { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; margin: 6px 0 12px; }
    .associees { font-size: 12px; color: var(--vert-texte); background: var(--menthe-pale); padding: 1px 8px; border-radius: 4px; }

    .suivi { list-style: none; display: grid; grid-template-columns: repeat(5, 1fr); margin: 0 0 12px; padding: 0; counter-reset: etape; }
    .suivi li { position: relative; font-size: 11.5px; color: var(--texte-secondaire); padding-top: 16px; text-align: center; }
    .suivi li::before { content: ''; position: absolute; top: 4px; left: 0; right: 0; height: 3px; background: var(--bordure); }
    .suivi li::after { content: ''; position: absolute; top: 0; left: calc(50% - 5px); width: 11px; height: 11px; border-radius: 50%;
      background: var(--blanc); border: 2px solid var(--bordure); box-sizing: border-box; }
    .suivi li.fait { color: var(--vert-fonce); }
    .suivi li.fait::before { background: var(--sauge); }
    .suivi li.fait::after { background: var(--sauge); border-color: var(--sauge); }
    .suivi li.courant { font-weight: 600; }
    .suivi li.courant::after { background: var(--blanc); border-color: var(--vert-fonce); box-shadow: 0 0 0 4px var(--menthe);
      animation: courant 1.6s ease-in-out infinite; }
    @keyframes courant { 50% { box-shadow: 0 0 0 7px var(--menthe-pale); } }
    .rdv { background: var(--menthe-pale); padding: 8px 12px; border-radius: 6px; margin-bottom: 10px; color: var(--vert-fonce); }
    .ligne-bas { display: flex; align-items: center; gap: 8px; flex-wrap: wrap; font-size: 12.5px; }
    .calme { margin-bottom: 12px; }
    .historique { background: var(--blanc); border: 1px solid var(--bordure); border-radius: var(--rayon); padding: 10px 16px; }
    .historique table { margin-top: 8px; font-size: 13px; }

    .filtres { display: flex; gap: 4px; background: var(--menthe-pale); padding: 3px; border-radius: 7px; }
    .filtres button { font: inherit; font-size: 12.5px; border: none; background: none; padding: 4px 10px; border-radius: 5px;
      color: var(--vert-texte); cursor: pointer; }
    .filtres button.actif { background: var(--blanc); color: var(--vert-fonce); font-weight: 600; box-shadow: 0 1px 2px rgba(0, 0, 0, 0.08); }
    .mur { display: grid; gap: 10px; grid-template-columns: repeat(auto-fill, minmax(170px, 1fr)); }
    .tuile { font: inherit; text-align: left; cursor: pointer; background: var(--blanc); border: 1px solid var(--bordure);
      border-radius: var(--rayon); padding: 10px 12px 8px; color: var(--texte); transition: border-color 0.2s, transform 0.2s; }
    .tuile:hover { border-color: var(--sauge-clair); transform: translateY(-1px); }
    .tuile.en-intervention { border-color: var(--sauge); background: linear-gradient(180deg, var(--menthe-pale), var(--blanc) 60%); }
    .tuile.alerte { border-color: var(--rouge); background: var(--rouge-pale); }
    .tuile-haut { display: flex; justify-content: space-between; align-items: center; gap: 6px; }
    .tuile-nom { font-weight: 600; font-size: 13px; color: var(--vert-fonce); white-space: nowrap; overflow: hidden; text-overflow: ellipsis; }
    .puce { font-size: 10.5px; font-weight: 600; color: var(--blanc); background: var(--vert-fonce); padding: 0 6px; border-radius: 3px; }
    .petit { font-size: 11.5px; }
    .valeurs { display: flex; justify-content: space-between; align-items: baseline; margin-top: 4px; }
    .grand { font-size: 24px; font-weight: 600; color: var(--vert-fonce); }
    .moyen { font-size: 16px; font-weight: 600; color: var(--vert-texte); }
    .unite { font-size: 11px; color: var(--texte-secondaire); margin-left: 2px; }
    .anormal { color: var(--rouge-texte); }
    .courbe { height: 30px; margin-top: 2px; }

    @media (max-width: 1100px) { .plan { grid-template-columns: minmax(0, 1fr); } .indicateurs { grid-template-columns: repeat(2, 1fr); } }
    @media (prefers-reduced-motion: reduce) { .voyant, .suivi li.courant::after, .intervention { animation: none; } }
  `
})
export class Urgences implements OnInit {
  private readonly urgences = inject(UrgenceService);
  private readonly dashboard = inject(DashboardService);
  private readonly router = inject(Router);
  private readonly destroyRef = inject(DestroyRef);

  protected readonly prises = signal<PriseEnCharge[]>([]);
  protected readonly surveillance = signal<Surveillance[]>([]);
  protected readonly erreur = signal('');
  protected readonly maintenant = signal(Date.now());
  protected readonly filtre = signal<Filtre>('tous');
  protected readonly enCloture = signal<number | null>(null);
  protected readonly libelle = libelle;
  protected readonly couverture = couverture;
  protected readonly suivi = suiviAmbulance;

  private readonly toutes = computed(() => interventions(this.prises()));
  protected readonly enCours = computed(() => this.toutes().filter(i => estActive(i.pec)));
  protected readonly cloturees = computed(() => this.toutes().filter(i => i.pec.statutIntervention === 'CLOTUREE'
    || (i.pec.action === 'RENDEZ_VOUS' && !estActive(i.pec) && i.pec.statutIntervention !== 'ECHEC')));
  protected readonly echecs = computed(() => this.toutes().filter(i => i.pec.statutIntervention === 'ECHEC'));

  protected readonly critiques = computed(() => this.prises().filter(p => p.niveau === 'CRITIQUE').length);

  protected readonly delaiMoyen = computed(() => {
    const durees = this.toutes().map(i => duree(i.pec)).filter((d): d is number => d !== null);
    return durees.length ? durees.reduce((a, b) => a + b, 0) / durees.length : null;
  });

  private readonly patientsEnIntervention = computed(() => new Set(this.enCours().map(i => i.pec.identifiantPatient)));

  protected readonly capteursActifs = computed(() =>
    this.surveillance().filter(s => s.derniere && this.maintenant() - new Date(s.derniere.date).getTime() < 30_000).length);
  protected readonly fluxEnLigne = computed(() => this.capteursActifs() > 0);

  private readonly parId = computed(() => new Map(this.surveillance().map(s => [s.patient.id, s])));

  protected readonly tuiles = computed(() => {
    const rang = { ELEVE: 0, MOYEN: 1, FAIBLE: 2 };
    return this.surveillance()
      .filter(s => this.filtre() === 'tous'
        || (this.filtre() === 'risque' && s.patient.niveauRisque === 'ELEVE')
        || (this.filtre() === 'intervention' && this.enIntervention(s.patient.id)))
      .sort((a, b) => Number(this.horsNorme(b)) - Number(this.horsNorme(a))
        || Number(this.enIntervention(b.patient.id)) - Number(this.enIntervention(a.patient.id))
        || rang[a.patient.niveauRisque] - rang[b.patient.niveauRisque]
        || a.patient.nom.localeCompare(b.patient.nom));
  });

  ngOnInit(): void {
    this.chargerInterventions();
    this.chargerSurveillance();
    const minuteries = [
      setInterval(() => this.maintenant.set(Date.now()), 1000),
      setInterval(() => this.chargerInterventions(), 5000),
      setInterval(() => this.chargerSurveillance(), 3000)
    ];
    this.destroyRef.onDestroy(() => minuteries.forEach(clearInterval));
  }

  private chargerInterventions(): void {
    this.urgences.prisesEnCharge().subscribe({
      next: liste => {
        this.prises.set(liste);
        this.erreur.set('');
      },
      error: e => this.erreur.set(messageErreur(e))
    });
  }

  private chargerSurveillance(): void {
    this.dashboard.surveillance().subscribe({
      next: liste => this.surveillance.set(liste),
      error: e => this.erreur.set(messageErreur(e))
    });
  }

  protected cloturer(pec: PriseEnCharge): void {
    this.enCloture.set(pec.id);
    this.urgences.cloturer(pec.id).subscribe({
      next: () => {
        this.enCloture.set(null);
        this.chargerInterventions();
      },
      error: e => {
        this.enCloture.set(null);
        this.erreur.set(messageErreur(e));
      }
    });
  }

  protected ilYA(date: string): string {
    return ilYA(date, this.maintenant());
  }

  protected nom(id: string): string {
    const s = this.parId().get(id);
    return s ? `${s.patient.prenom} ${s.patient.nom}` : `Patient ${id}`;
  }

  protected details(id: string): string {
    const p = this.parId().get(id)?.patient;
    if (!p?.profil) return '';
    return `${p.profil.age} ans, ${p.profil.sexe === 'F' ? 'femme' : 'homme'} · ${p.profil.ville}`;
  }

  protected enIntervention(id: string): boolean {
    return this.patientsEnIntervention().has(id);
  }

  protected fcAnormale(s: Surveillance): boolean {
    const fc = s.derniere?.frequenceCardiaque;
    return fc !== undefined && (fc > 120 || fc < 40);
  }

  protected horsNorme(s: Surveillance): boolean {
    return this.fcAnormale(s) || (s.derniere?.saturationO2 ?? 100) < 90;
  }

  protected ouvrir(id: string): void {
    this.router.navigate(['/medecin/patients', id]);
  }
}
