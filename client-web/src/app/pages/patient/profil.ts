import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { PortailService } from '../../core/api/portail.service';
import { messageErreur } from '../../core/erreurs';
import { Patient } from '../../core/models';

@Component({
  selector: 'app-profil-patient',
  imports: [FormsModule],
  template: `
    <div class="page-titre">
      <div>
        <h1>Profil</h1>
        <p class="sous-titre">L'identifiant patient et le matricule d'assuré ne sont pas modifiables.</p>
      </div>
    </div>

    @if (message()) { <div class="message" role="status">{{ message() }}</div> }
    @if (erreur()) { <div class="message message-critique" role="alert">{{ erreur() }}</div> }

    @if (profil(); as p) {
      <div class="deux-colonnes">
        <section class="carte">
          <div class="carte-titre"><h2>Identité</h2></div>
          <dl class="fiche-identite">
            <dt>Nom</dt><dd>{{ p.prenom }} {{ p.nom }}</dd>
            <dt>Identifiant patient</dt><dd class="mono">{{ p.identifiantPatient }}</dd>
            <dt>Matricule CNAM</dt><dd class="mono">{{ p.matriculeAssure }}</dd>
            <dt>Compte</dt><dd>{{ p.compte }}</dd>
          </dl>
        </section>

        <form class="carte pile" (ngSubmit)="enregistrer()">
          <div class="carte-titre"><h2>Coordonnées</h2></div>
          <div class="champ"><label for="email">Adresse e-mail</label>
            <input id="email" name="email" type="email" [(ngModel)]="email"></div>
          <div class="champ"><label for="telephone">Téléphone</label>
            <input id="telephone" name="telephone" [(ngModel)]="telephone"></div>
          <div class="champ"><label for="adresse">Adresse</label>
            <input id="adresse" name="adresse" [(ngModel)]="adresse"></div>
          <button class="btn btn-principal" type="submit">Enregistrer</button>
        </form>
      </div>
    }
  `,
  styles: `
    .fiche-identite { display: grid; grid-template-columns: 160px 1fr; gap: 10px 12px; margin: 0; }
    .fiche-identite dt { color: var(--texte-secondaire); }
    .fiche-identite dd { margin: 0; font-weight: 500; }
  `
})
export class ProfilPatient implements OnInit {
  private readonly portail = inject(PortailService);

  protected readonly profil = signal<Patient | null>(null);
  protected readonly message = signal('');
  protected readonly erreur = signal('');
  protected email = '';
  protected telephone = '';
  protected adresse = '';

  ngOnInit(): void {
    this.portail.monProfil().subscribe({
      next: p => this.afficher(p),
      error: e => this.erreur.set(messageErreur(e))
    });
  }

  protected enregistrer(): void {
    this.message.set('');
    this.erreur.set('');
    this.portail.modifierCoordonnees({ email: this.email, telephone: this.telephone, adresse: this.adresse }).subscribe({
      next: p => {
        this.afficher(p);
        this.message.set('Coordonnées enregistrées.');
      },
      error: e => this.erreur.set(messageErreur(e))
    });
  }

  private afficher(p: Patient): void {
    this.profil.set(p);
    this.email = p.email;
    this.telephone = p.telephone;
    this.adresse = p.adresse;
  }
}
