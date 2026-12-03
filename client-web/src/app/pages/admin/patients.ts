import { Component, OnInit, inject, signal } from '@angular/core';
import { PortailService } from '../../core/api/portail.service';
import { messageErreur } from '../../core/erreurs';
import { Patient } from '../../core/models';

@Component({
  selector: 'app-patients-admin',
  template: `
    <div class="page-titre">
      <div>
        <h1>Patients</h1>
        <p class="sous-titre">Comptes patients du portail (service REST). Données fictives.</p>
      </div>
    </div>

    @if (erreur()) { <div class="message message-critique" role="alert">{{ erreur() }}</div> }

    <section class="carte">
      <table class="tableau">
        <thead><tr><th>Compte</th><th>Patient</th><th>Identifiant</th><th>Matricule CNAM</th><th>E-mail</th><th>Téléphone</th></tr></thead>
        <tbody>
          @for (p of patients(); track p.id) {
            <tr>
              <td>{{ p.compte }}</td>
              <td><strong>{{ p.prenom }} {{ p.nom }}</strong></td>
              <td class="mono">{{ p.identifiantPatient }}</td>
              <td class="mono">{{ p.matriculeAssure }}</td>
              <td>{{ p.email }}</td>
              <td>{{ p.telephone }}</td>
            </tr>
          } @empty {
            <tr><td colspan="6" class="vide">Aucun patient.</td></tr>
          }
        </tbody>
      </table>
    </section>
  `
})
export class PatientsAdmin implements OnInit {
  private readonly portail = inject(PortailService);
  protected readonly patients = signal<Patient[]>([]);
  protected readonly erreur = signal('');

  ngOnInit(): void {
    this.portail.patients().subscribe({
      next: page => this.patients.set(page.content),
      error: e => this.erreur.set(messageErreur(e))
    });
  }
}
