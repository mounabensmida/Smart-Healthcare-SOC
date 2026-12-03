import { DatePipe, DecimalPipe } from '@angular/common';
import { Component, OnInit, computed, inject, input, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { DashboardService } from '../../core/api/dashboard.service';
import { libelle, messageErreur } from '../../core/erreurs';
import { PatientDossier } from '../../core/models';

/** Dossier patient : profil, constantes, alertes, traitement et fiches d'urgence en UNE requête GraphQL. */
@Component({
  selector: 'app-dossier-patient',
  imports: [DatePipe, DecimalPipe, RouterLink],
  template: `
    <a routerLink="/medecin/patients">Retour à la liste</a>

    @if (erreur()) { <div class="message message-critique" role="alert" style="margin-top: 12px;">{{ erreur() }}</div> }

    @if (dossier(); as d) {
      <div class="page-titre" style="margin-top: 10px;">
        <div>
          <h1>{{ d.prenom }} {{ d.nom }}</h1>
          <p class="sous-titre">{{ d.service }} · {{ d.pathologie }} · identifiant <span class="mono">{{ d.id }}</span></p>
        </div>
        <span class="badge" [class.badge-fort]="d.niveauRisque === 'ELEVE'">Risque {{ libelle(d.niveauRisque).toLowerCase() }}</span>
      </div>

      <div class="deux-colonnes">
        <div class="pile">
          <section class="carte">
            <div class="carte-titre"><h2>Fréquence cardiaque</h2><span class="sous-titre">{{ (d.constantes ?? []).length }} dernières mesures</span></div>
            <svg class="courbe" viewBox="0 0 300 70" role="img" [attr.aria-label]="'Fréquence cardiaque : ' + frequences().join(', ') + ' bpm'">
              <polyline [attr.points]="points()" />
            </svg>
            <table class="tableau">
              <thead><tr><th>Date</th><th>FC (bpm)</th><th>SpO2 (%)</th><th>Température</th></tr></thead>
              <tbody>
                @for (c of d.constantes; track c.date) {
                  <tr>
                    <td>{{ c.date | date: 'd MMM, HH:mm' }}</td>
                    <td [class.hors-norme]="c.frequenceCardiaque > 120 || c.frequenceCardiaque < 40">{{ c.frequenceCardiaque }}</td>
                    <td [class.hors-norme]="c.saturationO2 < 90">{{ c.saturationO2 }}</td>
                    <td>{{ c.temperature | number: '1.1-1' }} °C</td>
                  </tr>
                }
              </tbody>
            </table>
          </section>

          <section class="carte">
            <div class="carte-titre">
              <h2>Historique des soins</h2>
              <div class="ligne">
                <button class="btn btn-discret" type="button" [disabled]="offset() === 0" (click)="page(-4)">Précédents</button>
                <button class="btn btn-discret" type="button" [disabled]="soins().length < 4" (click)="page(4)">Suivants</button>
              </div>
            </div>
            @for (s of soins(); track s.date + s.type) {
              <div class="soin"><span class="sous-titre">{{ s.date | date: 'd MMM y' }} · </span><strong>{{ s.type }}</strong> · {{ s.description }}</div>
            } @empty { <p class="vide">Aucun autre soin.</p> }
          </section>
        </div>

        <div class="pile">
          <section class="carte">
            <div class="carte-titre"><h2>Fiches d'urgence</h2></div>
            @for (f of d.fichesUrgence; track f.reference + f.date) {
              <div class="soin">
                <strong>{{ libelle(f.type) }}</strong> · {{ libelle(f.action) }} {{ f.reference }}
                <div class="sous-titre">{{ f.date | date: 'd MMM, HH:mm' }} · droits
                  <span [class.refus]="f.droits !== 'ELIGIBLE'">{{ libelle(f.droits).toLowerCase() }}</span></div>
              </div>
            } @empty { <p class="vide">Aucune intervention d'urgence.</p> }
          </section>

          <section class="carte">
            <div class="carte-titre"><h2>Alertes récentes</h2></div>
            @for (a of d.alertes; track a.date) {
              <div class="soin ligne">
                <span class="badge" [class.badge-critique]="a.niveau === 'CRITIQUE'">{{ libelle(a.niveau) }}</span>
                <span>{{ libelle(a.type) }}</span>
                <span class="sous-titre">{{ a.date | date: 'd MMM, HH:mm' }}</span>
              </div>
            } @empty { <p class="vide">Aucune alerte.</p> }
          </section>

          <section class="carte">
            <div class="carte-titre"><h2>Traitement en cours</h2></div>
            @for (t of d.traitements; track t.medicament) {
              <div class="soin"><strong>{{ t.medicament }}</strong><div class="sous-titre">{{ t.posologie }}</div></div>
            } @empty { <p class="vide">Aucun traitement en cours.</p> }
          </section>
        </div>
      </div>
    }
  `,
  styles: `
    .courbe { width: 100%; height: 70px; margin-bottom: 8px; background: var(--menthe-pale); }
    .courbe polyline { fill: none; stroke: var(--vert-fonce); stroke-width: 1.6; }
    .hors-norme { color: var(--rouge-texte); font-weight: 600; }
    .soin { padding: 8px 0; border-bottom: 1px solid var(--bordure); }
    .refus { color: var(--rouge-texte); font-weight: 500; }
  `
})
export class DossierPatient implements OnInit {
  private readonly dashboard = inject(DashboardService);

  /** Paramètre de l'URL /medecin/patients/:id (withComponentInputBinding). */
  readonly id = input.required<string>();

  protected readonly dossier = signal<PatientDossier | null>(null);
  protected readonly soins = signal<NonNullable<PatientDossier['historiqueSoins']>>([]);
  protected readonly offset = signal(0);
  protected readonly erreur = signal('');
  protected readonly libelle = libelle;

  /** Mesures de la plus ancienne à la plus récente, pour la courbe. */
  protected readonly frequences = computed(() =>
    [...(this.dossier()?.constantes ?? [])].reverse().map(c => c.frequenceCardiaque));

  protected readonly points = computed(() => {
    const valeurs = this.frequences();
    if (valeurs.length < 2) return '';
    const min = Math.min(...valeurs) - 5;
    const max = Math.max(...valeurs) + 5;
    return valeurs.map((v, i) => `${(i * 300) / (valeurs.length - 1)},${70 - ((v - min) * 70) / (max - min)}`).join(' ');
  });

  ngOnInit(): void {
    this.dashboard.dossier(this.id()).subscribe({
      next: d => {
        if (!d) {
          this.erreur.set('Patient introuvable dans le tableau de bord.');
          return;
        }
        this.dossier.set(d);
        this.soins.set(d.historiqueSoins ?? []);
      },
      error: e => this.erreur.set(messageErreur(e))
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
