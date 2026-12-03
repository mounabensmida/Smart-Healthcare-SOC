import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, DestroyRef, OnInit, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { DashboardService } from '../../core/api/dashboard.service';
import { libelle, messageErreur } from '../../core/erreurs';
import { Constante, PatientDossier } from '../../core/models';
import { Courbe, Point } from '../../shared/courbe';
import { Ecg } from '../../shared/ecg';

/**
 * Dossier patient présenté comme un moniteur de chevet : constantes en direct (actualisées toutes les 3 s),
 * courbes avec seuils, identité médicale, alertes, interventions, traitement et historique des soins.
 * Le dossier complet arrive en UNE requête GraphQL ; ensuite seuls les champs qui changent sont redemandés.
 */
@Component({
  selector: 'app-dossier-patient',
  imports: [DatePipe, DecimalPipe, RouterLink, Courbe, Ecg],
  template: `
    <a routerLink="/medecin/patients">Retour à la liste des patients</a>

    @if (erreur()) { <div class="message message-critique" role="alert" style="margin-top: 12px;">{{ erreur() }}</div> }

    @if (dossier(); as d) {
      <header class="identite">
        <div class="avatar" aria-hidden="true">{{ d.prenom[0] }}{{ d.nom[0] }}</div>
        <div class="qui">
          <h1>{{ d.prenom }} {{ d.nom }}</h1>
          <p class="sous-titre">
            @if (d.profil; as p) { {{ p.age }} ans · {{ p.sexe === 'F' ? 'Femme' : 'Homme' }} · {{ p.ville }} · }
            {{ d.service }} · {{ d.pathologie }}
          </p>
        </div>
        <div class="etiquettes">
          <span class="badge" [class.badge-fort]="d.niveauRisque === 'ELEVE'">Risque {{ libelle(d.niveauRisque).toLowerCase() }}</span>
          @if (d.profil?.groupeSanguin) { <span class="badge">Groupe {{ d.profil?.groupeSanguin }}</span> }
          @if (d.profil?.allergies && d.profil?.allergies !== 'Aucune') {
            <span class="badge badge-alerte">Allergie : {{ d.profil?.allergies }}</span>
          }
        </div>
      </header>

      <!-- ------------------------------------------------------------- moniteur -->
      <section class="moniteur" aria-label="Constantes vitales en direct">
        <div class="ecran">
          <div class="ecran-haut">
            <span>II · ECG</span>
            <span class="direct" [class.coupe]="!enDirect()">{{ enDirect() ? 'EN DIRECT' : 'SIGNAL PERDU' }}</span>
          </div>
          <app-ecg [frequence]="derniere()?.frequenceCardiaque ?? null" [alerte]="fcAnormale()" />
          <div class="ecran-bas">Tracé simulé au rythme de la fréquence mesurée · dernière mesure
            {{ derniere() ? (derniere()!.date | date: 'HH:mm:ss') : '-' }}</div>
        </div>
        <div class="valeurs">
          <div class="vital" [class.alerte]="fcAnormale()">
            <div class="vital-titre">FC <span>bpm</span></div>
            <div class="vital-valeur">{{ derniere()?.frequenceCardiaque ?? '--' }}</div>
            <div class="vital-bornes">40 - 120</div>
          </div>
          <div class="vital" [class.alerte]="spo2Anormale()">
            <div class="vital-titre">SpO2 <span>%</span></div>
            <div class="vital-valeur">{{ derniere()?.saturationO2 ?? '--' }}</div>
            <div class="vital-bornes">90 - 100</div>
          </div>
          <div class="vital" [class.alerte]="(derniere()?.temperature ?? 37) >= 39">
            <div class="vital-titre">Temp. <span>°C</span></div>
            <div class="vital-valeur petite">{{ derniere() ? (derniere()!.temperature | number: '1.1-1') : '--' }}</div>
            <div class="vital-bornes">36,0 - 39,0</div>
          </div>
        </div>
      </section>

      <div class="deux-colonnes">
        <div class="pile">
          <section class="carte">
            <div class="carte-titre"><h2>Fréquence cardiaque</h2><span class="sous-titre">{{ pointsFc().length }} mesures récentes</span></div>
            <app-courbe titre="Fréquence cardiaque" [points]="pointsFc()" [min]="40" [max]="160" [pas]="20"
                        [seuilHaut]="120" [seuilBas]="null" />
          </section>
          <section class="carte">
            <div class="carte-titre"><h2>Saturation en oxygène</h2><span class="sous-titre">zone critique sous 90 %</span></div>
            <app-courbe titre="Saturation en oxygène" [points]="pointsSpo2()" [min]="80" [max]="100" [pas]="5"
                        [seuilBas]="90" />
          </section>

          <section class="carte">
            <div class="carte-titre">
              <h2>Historique des soins</h2>
              <div class="ligne">
                <button class="btn btn-discret" type="button" [disabled]="offset() === 0" (click)="page(-4)">Précédents</button>
                <button class="btn btn-discret" type="button" [disabled]="soins().length < 4" (click)="page(4)">Suivants</button>
              </div>
            </div>
            <ol class="chronologie">
              @for (s of soins(); track s.date + s.type) {
                <li><span class="sous-titre">{{ s.date | date: 'd MMM y' }}</span><strong>{{ s.type }}</strong><span>{{ s.description }}</span></li>
              } @empty { <p class="vide">Aucun autre soin.</p> }
            </ol>
          </section>
        </div>

        <div class="pile">
          @if (d.profil; as p) {
            <section class="carte">
              <div class="carte-titre"><h2>Fiche médicale</h2></div>
              <dl class="fiche-medicale">
                <dt>Naissance</dt><dd>{{ p.dateNaissance | date: 'd MMMM y' }}</dd>
                <dt>Antécédents</dt><dd>{{ p.antecedents }}</dd>
                <dt>Allergies</dt><dd [class.refus]="p.allergies !== 'Aucune'">{{ p.allergies }}</dd>
                <dt>Médecin traitant</dt><dd>{{ p.medecinTraitant }}</dd>
                <dt>Adresse</dt><dd>{{ p.adresse }}, {{ p.ville }}</dd>
                <dt>Téléphone</dt><dd class="mono">{{ p.telephone }}</dd>
                <dt>À prévenir</dt><dd>{{ p.contactUrgence }}</dd>
              </dl>
            </section>
          }

          <section class="carte">
            <div class="carte-titre"><h2>Alertes récentes</h2></div>
            @for (a of alertes(); track a.date + a.type) {
              <div class="element ligne">
                <span class="badge" [class.badge-critique]="a.niveau === 'CRITIQUE'">{{ libelle(a.niveau) }}</span>
                <span>{{ libelle(a.type) }}</span>
                <span class="espace"></span>
                <span class="sous-titre">{{ a.date | date: 'd MMM, HH:mm' }}</span>
              </div>
            } @empty { <p class="vide">Aucune alerte.</p> }
          </section>

          <section class="carte">
            <div class="carte-titre"><h2>Interventions d'urgence</h2></div>
            @for (f of fiches(); track f.reference + f.date) {
              <div class="element" [class.fiche-critique]="f.niveau === 'CRITIQUE'">
                <div class="ligne">
                  @if (f.niveau) { <span class="badge" [class.badge-critique]="f.niveau === 'CRITIQUE'">{{ libelle(f.niveau) }}</span> }
                  <strong>{{ libelle(f.type) }}</strong>
                  <span class="espace"></span>
                  <span class="sous-titre">{{ f.date | date: 'd MMM, HH:mm' }}</span>
                </div>
                <div class="sous-titre">{{ libelle(f.action) }} · <span class="mono">{{ f.reference }}</span>
                  @if (f.droits !== 'ELIGIBLE') { · <span class="refus">{{ libelle(f.droits).toLowerCase() }}</span> }
                </div>
              </div>
            } @empty { <p class="vide">Aucune intervention d'urgence.</p> }
          </section>

          <section class="carte">
            <div class="carte-titre"><h2>Traitement en cours</h2></div>
            @for (t of d.traitements; track t.medicament) {
              <div class="element"><strong>{{ t.medicament }}</strong><div class="sous-titre">{{ t.posologie }}</div></div>
            } @empty { <p class="vide">Aucun traitement en cours.</p> }
          </section>
        </div>
      </div>
    }
  `,
  styles: `
    .identite { display: flex; align-items: center; gap: 16px; margin: 12px 0 16px; flex-wrap: wrap; }
    .avatar { width: 52px; height: 52px; border-radius: 50%; display: grid; place-items: center; font-weight: 600; font-size: 18px;
      background: var(--menthe); color: var(--vert-fonce); }
    .qui { flex: 1; min-width: 220px; }
    .etiquettes { display: flex; gap: 6px; flex-wrap: wrap; }

    .moniteur { display: grid; grid-template-columns: minmax(0, 1fr) 300px; background: #1f3a30; border-radius: 10px; padding: 12px;
      gap: 12px; margin-bottom: 16px; color: #e9f5ee; }
    .ecran-haut, .ecran-bas { display: flex; justify-content: space-between; font-size: 11.5px; color: #8cb8a8; padding: 0 2px 6px; }
    .ecran-bas { padding: 6px 2px 0; }
    .direct { font-weight: 600; letter-spacing: 0.06em; color: #bcd8c1; }
    .direct::before { content: ''; display: inline-block; width: 7px; height: 7px; border-radius: 50%; background: #bcd8c1; margin-right: 6px;
      animation: clignote 1.4s infinite; }
    .direct.coupe { color: #ff9aa2; }
    .direct.coupe::before { background: #ff9aa2; animation: none; }
    @keyframes clignote { 50% { opacity: 0.25; } }
    .valeurs { display: grid; grid-template-rows: repeat(3, 1fr); gap: 8px; }
    .vital { background: #284a3d; border-radius: 6px; padding: 6px 12px; display: grid; grid-template-columns: 1fr auto;
      grid-template-areas: 'titre valeur' 'bornes valeur'; align-items: center; border-left: 3px solid #5b8e7d; }
    .vital-titre { grid-area: titre; font-size: 12px; font-weight: 600; color: #bcd8c1; }
    .vital-titre span { font-weight: 400; color: #8cb8a8; }
    .vital-bornes { grid-area: bornes; font-size: 11px; color: #8cb8a8; }
    .vital-valeur { grid-area: valeur; font-size: 38px; font-weight: 600; line-height: 1; color: #ffffff; font-variant-numeric: tabular-nums; }
    .vital-valeur.petite { font-size: 30px; }
    .vital.alerte { border-left-color: var(--rouge); background: #5a2a2f; animation: alarme 1s step-end infinite; }
    .vital.alerte .vital-valeur { color: #ffd6da; }
    @keyframes alarme { 50% { background: #284a3d; } }

    .chronologie { list-style: none; margin: 0; padding: 0 0 0 14px; border-left: 2px solid var(--menthe); }
    .chronologie li { position: relative; padding: 0 0 12px 8px; display: flex; flex-direction: column; }
    .chronologie li::before { content: ''; position: absolute; left: -21px; top: 5px; width: 10px; height: 10px; border-radius: 50%;
      background: var(--blanc); border: 2px solid var(--sauge); }
    .fiche-medicale { display: grid; grid-template-columns: 130px 1fr; gap: 6px 12px; margin: 0; }
    .fiche-medicale dt { color: var(--texte-secondaire); font-size: 12.5px; }
    .fiche-medicale dd { margin: 0; }
    .element { padding: 8px 0; border-bottom: 1px solid var(--bordure); }
    .element:last-child { border-bottom: none; }
    .refus { color: var(--rouge-texte); font-weight: 500; }
    .fiche-critique { border-left: 4px solid var(--rouge); padding-left: 10px; background: var(--rouge-pale); }
    .fiche-critique strong { color: var(--rouge-texte); }

    @media (max-width: 900px) { .moniteur { grid-template-columns: minmax(0, 1fr); } }
    @media (prefers-reduced-motion: reduce) { .direct::before, .vital.alerte { animation: none; } }
  `
})
export class DossierPatient implements OnInit {
  private readonly dashboard = inject(DashboardService);
  private readonly destroyRef = inject(DestroyRef);

  /** Paramètre de l'URL /medecin/patients/:id (withComponentInputBinding). */
  readonly id = input.required<string>();

  protected readonly dossier = signal<PatientDossier | null>(null);
  protected readonly constantes = signal<Constante[]>([]);   // de la plus récente à la plus ancienne
  protected readonly alertes = signal<NonNullable<PatientDossier['alertes']>>([]);
  protected readonly fiches = signal<NonNullable<PatientDossier['fichesUrgence']>>([]);
  protected readonly soins = signal<NonNullable<PatientDossier['historiqueSoins']>>([]);
  protected readonly offset = signal(0);
  protected readonly erreur = signal('');
  private readonly maintenant = signal(Date.now());
  protected readonly libelle = libelle;

  protected readonly derniere = computed(() => this.constantes()[0] ?? null);
  protected readonly enDirect = computed(() => {
    const d = this.derniere();
    return d !== null && this.maintenant() - new Date(d.date).getTime() < 30_000;
  });
  protected readonly fcAnormale = computed(() => {
    const fc = this.derniere()?.frequenceCardiaque;
    return fc !== undefined && (fc > 120 || fc < 40);
  });
  protected readonly spo2Anormale = computed(() => (this.derniere()?.saturationO2 ?? 100) < 90);

  /** Courbes : de la plus ancienne à la plus récente. */
  protected readonly pointsFc = computed<Point[]>(() =>
    [...this.constantes()].reverse().map(c => ({ valeur: c.frequenceCardiaque, date: c.date })));
  protected readonly pointsSpo2 = computed<Point[]>(() =>
    [...this.constantes()].reverse().map(c => ({ valeur: c.saturationO2, date: c.date })));

  ngOnInit(): void {
    this.dashboard.dossier(this.id()).subscribe({
      next: d => {
        if (!d) {
          this.erreur.set('Patient introuvable dans le tableau de bord.');
          return;
        }
        this.dossier.set(d);
        this.constantes.set(d.constantes ?? []);
        this.alertes.set(d.alertes ?? []);
        this.fiches.set(d.fichesUrgence ?? []);
        this.soins.set(d.historiqueSoins ?? []);
      },
      error: e => this.erreur.set(messageErreur(e))
    });
    const minuterie = setInterval(() => this.actualiser(), 3000);
    this.destroyRef.onDestroy(() => clearInterval(minuterie));
  }

  /** Rafraîchissement en direct : seuls les champs qui changent sont redemandés au serveur GraphQL. */
  private actualiser(): void {
    this.maintenant.set(Date.now());
    if (!this.dossier()) return;
    this.dashboard.direct(this.id()).subscribe({
      next: p => {
        this.constantes.set(p.constantes);
        this.alertes.set(p.alertes ?? []);
        this.fiches.set(p.fichesUrgence ?? []);
      },
      error: () => { /* on garde l'affichage précédent ; le bandeau passe en « signal perdu » */ }
    });
  }

  /** Page suivante ou précédente de l'historique : seul ce champ est redemandé au serveur. */
  protected page(pas: number): void {
    const nouveau = Math.max(0, this.offset() + pas);
    this.dashboard.historiqueSoins(this.id(), nouveau).subscribe({
      next: soins => {
        this.offset.set(nouveau);
        this.soins.set(soins);
      },
      error: e => this.erreur.set(messageErreur(e))
    });
  }
}
