import { DatePipe } from '@angular/common';
import { Component, OnInit, computed, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { PortailService } from '../../core/api/portail.service';
import { libelle, messageErreur } from '../../core/erreurs';
import { Medecin, Notification, Patient, RendezVous } from '../../core/models';

@Component({
  selector: 'app-accueil-patient',
  imports: [DatePipe, RouterLink],
  template: `
    <div class="page-titre">
      <div>
        <h1>Bonjour {{ profil()?.prenom }}</h1>
        <p class="sous-titre">Identifiant patient {{ profil()?.identifiantPatient }}</p>
      </div>
      <a class="btn btn-principal" routerLink="/patient/rendez-vous">Prendre rendez-vous</a>
    </div>

    @if (erreur()) { <div class="message message-critique" role="alert">{{ erreur() }}</div> }

    <div class="grille" style="margin-bottom: 16px;">
      <div class="indicateur"><div class="libelle">Rendez-vous à venir</div><div class="valeur">{{ prochains().length }}</div></div>
      <div class="indicateur"><div class="libelle">Notifications</div><div class="valeur">{{ notifications().length }}</div></div>
      <div class="indicateur"><div class="libelle">Rendez-vous au total</div><div class="valeur">{{ rendezVous().length }}</div></div>
    </div>

    <div class="deux-colonnes">
      <section class="carte">
        <div class="carte-titre"><h2>Prochains rendez-vous</h2><a routerLink="/patient/rendez-vous">Tout voir</a></div>
        @for (rdv of prochains(); track rdv.id) {
          <div class="ligne rdv">
            <div class="date">{{ rdv.debut | date: 'EEE d MMM' }}<br><span class="heure">{{ rdv.debut | date: 'HH:mm' }}</span></div>
            <div class="espace">
              <div><strong>{{ medecin(rdv.medecinId)?.nom }}</strong> · {{ medecin(rdv.medecinId)?.specialite }}</div>
              <div class="sous-titre">{{ rdv.motif }}</div>
            </div>
            <span class="badge" [class.badge-ok]="rdv.statut === 'CONFIRME'">{{ libelle(rdv.statut) }}</span>
          </div>
        } @empty {
          <p class="vide">Aucun rendez-vous à venir.</p>
        }
      </section>

      <section class="carte">
        <div class="carte-titre"><h2>Notifications</h2></div>
        @for (n of notifications().slice(0, 6); track n.id) {
          <div class="notif">
            <div>{{ n.message }}</div>
            <div class="sous-titre">{{ n.date | date: 'd MMM, HH:mm' }}</div>
          </div>
        } @empty {
          <p class="vide">Aucune notification.</p>
        }
      </section>
    </div>
  `,
  styles: `
    .rdv { padding: 10px 0; border-bottom: 1px solid var(--bordure); flex-wrap: nowrap; gap: 14px; }
    .date { min-width: 86px; color: var(--vert-fonce); font-weight: 500; text-transform: capitalize; }
    .heure { font-size: 18px; font-weight: 600; }
    .notif { padding: 8px 0; border-bottom: 1px solid var(--bordure); }
  `
})
export class AccueilPatient implements OnInit {
  private readonly portail = inject(PortailService);

  protected readonly profil = signal<Patient | null>(null);
  protected readonly rendezVous = signal<RendezVous[]>([]);
  protected readonly notifications = signal<Notification[]>([]);
  protected readonly medecins = signal<Medecin[]>([]);
  protected readonly erreur = signal('');
  protected readonly libelle = libelle;

  protected readonly prochains = computed(() =>
    this.rendezVous()
      .filter(r => (r.statut === 'CONFIRME' || r.statut === 'EN_ATTENTE') && new Date(r.debut) >= new Date())
      .sort((a, b) => a.debut.localeCompare(b.debut))
      .slice(0, 4)
  );

  ngOnInit(): void {
    forkJoin({
      profil: this.portail.monProfil(),
      rdv: this.portail.mesRendezVous(),
      notifications: this.portail.notifications(),
      medecins: this.portail.medecins()
    }).subscribe({
      next: r => {
        this.profil.set(r.profil);
        this.rendezVous.set(r.rdv.content);
        this.notifications.set(r.notifications);
        this.medecins.set(r.medecins);
      },
      error: e => this.erreur.set(messageErreur(e))
    });
  }

  protected medecin(id: number): Medecin | undefined {
    return this.medecins().find(m => m.id === id);
  }
}
