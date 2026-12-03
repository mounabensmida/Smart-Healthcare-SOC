import { DatePipe } from '@angular/common';
import { Component, OnInit, inject, signal } from '@angular/core';
import { forkJoin } from 'rxjs';
import { PortailService } from '../../core/api/portail.service';
import { messageErreur } from '../../core/erreurs';
import { Medecin, Ordonnance } from '../../core/models';

@Component({
  selector: 'app-ordonnances-patient',
  imports: [DatePipe],
  template: `
    <div class="page-titre">
      <div>
        <h1>Ordonnances</h1>
        <p class="sous-titre">Historique de vos prescriptions, de la plus récente à la plus ancienne.</p>
      </div>
    </div>

    @if (erreur()) { <div class="message message-critique" role="alert">{{ erreur() }}</div> }

    @for (o of ordonnances(); track o.id) {
      <article class="carte ordonnance">
        <div class="carte-titre">
          <h2>{{ o.date | date: 'd MMMM y' }}</h2>
          <span class="sous-titre">{{ medecin(o.medecinId)?.nom }}</span>
        </div>
        <div class="medicaments">{{ o.medicaments }}</div>
        @if (o.instructions) { <p class="sous-titre">{{ o.instructions }}</p> }
      </article>
    } @empty {
      <div class="carte"><p class="vide">Aucune ordonnance pour le moment.</p></div>
    }
  `,
  styles: `
    .ordonnance { border-left: 4px solid var(--sauge); border-radius: 0; margin-bottom: 12px; }
    .medicaments { font-weight: 500; margin-bottom: 4px; }
  `
})
export class OrdonnancesPatient implements OnInit {
  private readonly portail = inject(PortailService);
  protected readonly ordonnances = signal<Ordonnance[]>([]);
  protected readonly medecins = signal<Medecin[]>([]);
  protected readonly erreur = signal('');

  ngOnInit(): void {
    forkJoin({ ordonnances: this.portail.mesOrdonnances(), medecins: this.portail.medecins() }).subscribe({
      next: r => {
        this.ordonnances.set(r.ordonnances.content);
        this.medecins.set(r.medecins);
      },
      error: e => this.erreur.set(messageErreur(e))
    });
  }

  protected medecin(id: number): Medecin | undefined {
    return this.medecins().find(m => m.id === id);
  }
}
