import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { DashboardService } from '../../core/api/dashboard.service';
import { libelle, messageErreur } from '../../core/erreurs';
import { PatientDossier } from '../../core/models';

@Component({
  selector: 'app-patients-medecin',
  imports: [FormsModule],
  template: `
    <div class="page-titre">
      <div>
        <h1>Patients</h1>
        <p class="sous-titre">Filtrage dynamique (GraphQL) : chaque critère est facultatif.</p>
      </div>
    </div>

    <section class="carte">
      <form class="formulaire" style="margin-bottom: 14px;" (ngSubmit)="rechercher()">
        <div class="champ">
          <label for="service">Service hospitalier</label>
          <select id="service" name="service" [(ngModel)]="service">
            <option value="">Tous</option>
            @for (s of services; track s) { <option [value]="s">{{ s }}</option> }
          </select>
        </div>
        <div class="champ">
          <label for="pathologie">Pathologie</label>
          <input id="pathologie" name="pathologie" [(ngModel)]="pathologie" placeholder="Hypertension">
        </div>
        <div class="champ">
          <label for="risque">Niveau de risque</label>
          <select id="risque" name="risque" [(ngModel)]="niveauRisque">
            <option value="">Tous</option>
            <option value="ELEVE">Élevé</option>
            <option value="MOYEN">Moyen</option>
            <option value="FAIBLE">Faible</option>
          </select>
        </div>
        <button class="btn btn-principal" type="submit">Filtrer</button>
        <button class="btn btn-discret" type="button" (click)="reinitialiser()">Réinitialiser</button>
      </form>

      @if (erreur()) { <div class="message message-critique" role="alert">{{ erreur() }}</div> }

      <table class="tableau">
        <thead><tr><th>Identifiant</th><th>Patient</th><th>Âge</th><th>Ville</th><th>Service</th><th>Pathologie</th><th>Risque</th></tr></thead>
        <tbody>
          @for (p of patients(); track p.id) {
            <tr class="cliquable" (click)="ouvrir(p.id)" (keydown.enter)="ouvrir(p.id)" tabindex="0">
              <td class="mono">{{ p.id }}</td>
              <td><strong>{{ p.prenom }} {{ p.nom }}</strong></td>
              <td>{{ p.profil?.age ?? '-' }}</td>
              <td>{{ p.profil?.ville ?? '-' }}</td>
              <td>{{ p.service }}</td>
              <td>{{ p.pathologie }}</td>
              <td>
                <span class="badge" [class.badge-fort]="p.niveauRisque === 'ELEVE'"
                      [class.badge-info]="p.niveauRisque === 'FAIBLE'">{{ libelle(p.niveauRisque) }}</span>
              </td>
            </tr>
          } @empty {
            <tr><td colspan="7" class="vide">Aucun patient ne correspond à ces critères.</td></tr>
          }
        </tbody>
      </table>
    </section>
  `
})
export class PatientsMedecin implements OnInit {
  private readonly dashboard = inject(DashboardService);
  private readonly router = inject(Router);

  protected readonly services = ['Cardiologie', 'Pneumologie', 'Médecine générale', 'Endocrinologie'];
  protected service = '';
  protected pathologie = '';
  protected niveauRisque = '';
  protected readonly patients = signal<PatientDossier[]>([]);
  protected readonly erreur = signal('');
  protected readonly libelle = libelle;

  ngOnInit(): void {
    this.rechercher();
  }

  protected rechercher(): void {
    this.dashboard.patients(this.service || null, this.pathologie || null, this.niveauRisque || null).subscribe({
      next: liste => {
        this.patients.set(liste);
        this.erreur.set('');
      },
      error: e => this.erreur.set(messageErreur(e))
    });
  }

  protected reinitialiser(): void {
    this.service = '';
    this.pathologie = '';
    this.niveauRisque = '';
    this.rechercher();
  }

  protected ouvrir(id: string): void {
    this.router.navigate(['/medecin/patients', id]);
  }
}
