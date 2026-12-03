import { DatePipe, DecimalPipe } from '@angular/common';
import { HttpErrorResponse } from '@angular/common/http';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { PortailService } from '../../core/api/portail.service';
import { libelle, messageErreur } from '../../core/erreurs';
import { Creneau, Medecin, RendezVous } from '../../core/models';

interface Resultat { critique: boolean; titre: string; detail: string }

@Component({
  selector: 'app-rendez-vous-patient',
  imports: [DatePipe, DecimalPipe, FormsModule],
  template: `
    <div class="page-titre">
      <div>
        <h1>Rendez-vous</h1>
        <p class="sous-titre">Vos droits d'assurance sont vérifiés auprès de la CNAM (service SOAP) à chaque réservation.</p>
      </div>
    </div>

    @if (resultat(); as r) {
      <div class="message" [class.message-critique]="r.critique" role="status">
        <strong>{{ r.titre }}</strong>{{ r.detail }}
      </div>
    }

    <section class="carte" style="margin-bottom: 16px;">
      <div class="carte-titre"><h2>Créneaux disponibles</h2></div>
      <div class="formulaire" style="margin-bottom: 14px;">
        <div class="champ">
          <label for="date">Date</label>
          <input id="date" type="date" [(ngModel)]="date" (change)="chargerCreneaux()">
        </div>
        <div class="champ espace">
          <label for="motif">Motif de la consultation</label>
          <input id="motif" [(ngModel)]="motif" placeholder="Contrôle de tension">
        </div>
        @if (date) { <button class="btn btn-discret" type="button" (click)="date = ''; chargerCreneaux()">Toutes les dates</button> }
      </div>
      <table class="tableau">
        <thead><tr><th>Date</th><th>Heure</th><th>Médecin</th><th>Spécialité</th><th></th></tr></thead>
        <tbody>
          @for (c of creneaux(); track c.id) {
            <tr>
              <td>{{ c.debut | date: 'EEEE d MMMM' }}</td>
              <td>{{ c.debut | date: 'HH:mm' }} – {{ c.fin | date: 'HH:mm' }}</td>
              <td>{{ medecin(c.medecinId)?.nom }}</td>
              <td>{{ medecin(c.medecinId)?.specialite }}</td>
              <td style="text-align: right;">
                <button class="btn" type="button" [disabled]="enCours()" (click)="reserver(c)">Réserver</button>
              </td>
            </tr>
          } @empty {
            <tr><td colspan="5" class="vide">Aucun créneau disponible pour cette date.</td></tr>
          }
        </tbody>
      </table>
    </section>

    <section class="carte">
      <div class="carte-titre"><h2>Mes rendez-vous</h2></div>
      <table class="tableau">
        <thead><tr><th>Date</th><th>Médecin</th><th>Motif</th><th>Statut</th><th>Assurance</th><th>Remboursé</th><th></th></tr></thead>
        <tbody>
          @for (r of rendezVous(); track r.id) {
            <tr>
              <td>{{ r.debut | date: 'd MMM y, HH:mm' }}</td>
              <td>{{ medecin(r.medecinId)?.nom }}</td>
              <td>{{ r.motif }}</td>
              <td><span class="badge" [class.badge-ok]="r.statut === 'CONFIRME'">{{ libelle(r.statut) }}</span></td>
              <td>{{ libelle(r.statutAssurance) }}</td>
              <td>{{ r.montantRembourse | number: '1.0-2' }} DT</td>
              <td style="text-align: right;">
                @if (r.statut === 'CONFIRME' || r.statut === 'EN_ATTENTE') {
                  <button class="btn btn-danger" type="button" (click)="annuler(r)">Annuler</button>
                }
              </td>
            </tr>
          } @empty {
            <tr><td colspan="7" class="vide">Aucun rendez-vous.</td></tr>
          }
        </tbody>
      </table>
    </section>
  `
})
export class RendezVousPatient implements OnInit {
  private readonly portail = inject(PortailService);

  protected date = '';
  protected motif = 'Consultation';
  protected readonly creneaux = signal<Creneau[]>([]);
  protected readonly rendezVous = signal<RendezVous[]>([]);
  protected readonly medecins = signal<Medecin[]>([]);
  protected readonly resultat = signal<Resultat | null>(null);
  protected readonly enCours = signal(false);
  protected readonly libelle = libelle;

  ngOnInit(): void {
    this.portail.medecins().subscribe(m => this.medecins.set(m));
    this.chargerCreneaux();
    this.chargerRendezVous();
  }

  protected chargerCreneaux(): void {
    this.portail.creneauxDisponibles(this.date || undefined).subscribe({
      next: page => this.creneaux.set(page.content),
      error: e => this.resultat.set({ critique: true, titre: 'Créneaux indisponibles', detail: messageErreur(e) })
    });
  }

  private chargerRendezVous(): void {
    this.portail.mesRendezVous().subscribe(page =>
      this.rendezVous.set([...page.content].sort((a, b) => b.debut.localeCompare(a.debut))));
  }

  protected reserver(creneau: Creneau): void {
    this.enCours.set(true);
    this.resultat.set(null);
    this.portail.reserver(creneau.id, this.motif || 'Consultation').subscribe({
      next: rdv => {
        this.resultat.set(rdv.statut === 'CONFIRME'
          ? { critique: false, titre: 'Rendez-vous confirmé',
              detail: `Droits vérifiés : ${rdv.montantRembourse} DT seront remboursés.` }
          : { critique: false, titre: 'Rendez-vous enregistré',
              detail: "Le service d'assurance ne répond pas : la vérification sera refaite automatiquement." });
        this.fin();
      },
      error: (e: HttpErrorResponse) => {
        this.resultat.set(e.status === 422
          ? { critique: true, titre: "Prise en charge refusée par l'assurance", detail: motifs(e) }
          : { critique: true, titre: 'Réservation impossible', detail: messageErreur(e) });
        this.fin();
      }
    });
  }

  protected annuler(rdv: RendezVous): void {
    this.portail.annuler(rdv.id).subscribe({
      next: () => {
        this.resultat.set({ critique: false, titre: 'Rendez-vous annulé', detail: 'Le créneau est de nouveau disponible.' });
        this.fin();
      },
      error: e => this.resultat.set({ critique: true, titre: 'Annulation impossible', detail: messageErreur(e) })
    });
  }

  private fin(): void {
    this.enCours.set(false);
    this.chargerCreneaux();
    this.chargerRendezVous();
  }

  protected medecin(id: number): Medecin | undefined {
    return this.medecins().find(m => m.id === id);
  }
}

/** « Prise en charge refusée : [DROITS_EXPIRES, PLAFOND_DEPASSE] » devient « Droits expirés, Plafond dépassé ». */
function motifs(e: HttpErrorResponse): string {
  const message: string = e.error?.message ?? '';
  const codes = message.match(/\[(.*)\]/)?.[1]?.split(',').map(c => libelle(c.trim())) ?? [];
  return codes.length ? `Motif : ${codes.join(', ')}.` : message;
}
