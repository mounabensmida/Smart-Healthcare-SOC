import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DossierSoapService } from '../../core/api/dossier-soap.service';
import { messageErreur } from '../../core/erreurs';
import { OperationJournal } from '../../core/models';

/** Journal de traçabilité du service SOAP (opération consulterJournal) : qui a fait quoi, et quand. */
@Component({
  selector: 'app-journal',
  imports: [DatePipe, FormsModule],
  template: `
    <div class="page-titre">
      <div>
        <h1>Journal de traçabilité</h1>
        <p class="sous-titre">Chaque opération du service SOAP est enregistrée avec son auteur (en-tête X-Utilisateur ajouté par la Gateway).</p>
      </div>
    </div>

    <section class="carte">
      <form class="formulaire" style="margin-bottom: 14px;" (ngSubmit)="charger()">
        <div class="champ">
          <label for="utilisateur">Utilisateur</label>
          <input id="utilisateur" name="utilisateur" [(ngModel)]="utilisateur" placeholder="orchestrateur">
        </div>
        <button class="btn btn-principal" type="submit">Afficher</button>
        <span class="sous-titre">{{ operations().length }} opérations</span>
      </form>

      @if (erreur()) { <div class="message message-critique" role="alert">{{ erreur() }}</div> }

      <table class="tableau">
        <thead><tr><th>Date</th><th>Utilisateur</th><th>Opération</th><th>Référence</th></tr></thead>
        <tbody>
          @for (o of operations().slice(0, 100); track $index) {
            <tr>
              <td>{{ o.dateOperation | date: 'd MMM y, HH:mm:ss' }}</td>
              <td>{{ o.utilisateur }}</td>
              <td><span class="badge badge-info">{{ o.type }}</span></td>
              <td class="mono">{{ o.reference }}</td>
            </tr>
          } @empty {
            <tr><td colspan="4" class="vide">Aucune opération.</td></tr>
          }
        </tbody>
      </table>
    </section>
  `
})
export class Journal implements OnInit {
  private readonly soap = inject(DossierSoapService);
  protected utilisateur = '';
  protected readonly operations = signal<OperationJournal[]>([]);
  protected readonly erreur = signal('');

  ngOnInit(): void {
    this.charger();
  }

  protected charger(): void {
    this.soap.consulterJournal(this.utilisateur.trim()).subscribe({
      next: ops => {
        this.operations.set(ops);
        this.erreur.set('');
      },
      error: e => this.erreur.set(messageErreur(e))
    });
  }
}
