import { DecimalPipe } from '@angular/common';
import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { DossierSoapService } from '../core/api/dossier-soap.service';
import { libelle, messageErreur } from '../core/erreurs';
import { ResultatDroits } from '../core/models';

/** Vérification des droits CNAM : appel SOAP (verifierDroitsCNAM) depuis le navigateur, via la Gateway. */
@Component({
  selector: 'app-droits-assurance',
  imports: [DecimalPipe, FormsModule],
  template: `
    <div class="page-titre">
      <div>
        <h1>Droits assurance</h1>
        <p class="sous-titre">Vérification de la couverture d'un assuré auprès du service SOAP (opération verifierDroitsCNAM).</p>
      </div>
    </div>

    <div class="deux-colonnes">
      <form class="carte pile" (ngSubmit)="verifier()">
        <div class="carte-titre"><h2>Prestation</h2></div>
        <div class="formulaire">
          <div class="champ"><label for="patient">Identifiant patient</label>
            <input id="patient" name="patient" [(ngModel)]="identifiantPatient" class="mono"></div>
          <div class="champ"><label for="matricule">Matricule CNAM</label>
            <input id="matricule" name="matricule" [(ngModel)]="matricule" class="mono"></div>
        </div>
        <div class="formulaire">
          <div class="champ"><label for="lettre">Acte (lettre-clé)</label>
            <select id="lettre" name="lettre" [(ngModel)]="lettreCle">
              @for (l of lettres; track l.code) { <option [value]="l.code">{{ l.code }} · {{ l.texte }}</option> }
            </select></div>
          <div class="champ"><label for="coef">Coefficient</label>
            <input id="coef" name="coef" type="number" min="1" [(ngModel)]="coefficient"></div>
        </div>
        <div class="ligne">
          <button class="btn btn-principal" type="submit" [disabled]="enCours()">Vérifier les droits</button>
          <span class="sous-titre">Assurés fictifs :</span>
          @for (a of assures; track a.id) {
            <button class="btn btn-discret" type="button" (click)="choisir(a.id, a.matricule)">{{ a.id.slice(-2) }}</button>
          }
        </div>
      </form>

      <section class="carte">
        <div class="carte-titre"><h2>Résultat</h2></div>
        @if (erreur()) { <div class="message message-critique" role="alert">{{ erreur() }}</div> }
        @if (resultat(); as r) {
          @if (r.eligible) {
            <div class="message"><strong>Prise en charge accordée</strong>{{ r.priseEnCharge }}</div>
          } @else {
            <div class="message message-critique"><strong>Prise en charge refusée</strong>{{ motifs(r.motifs) }}</div>
          }
          <dl class="montants">
            <dt>Montant de l'acte</dt><dd>{{ r.montantActe | number: '1.2-2' }} DT</dd>
            <dt>Taux de remboursement</dt><dd>{{ r.taux }} %</dd>
            <dt>Montant remboursé</dt><dd><strong>{{ r.montantRembourse | number: '1.2-2' }} DT</strong></dd>
          </dl>
        } @else if (!erreur()) {
          <p class="vide">Saisissez une prestation puis lancez la vérification.</p>
        }
        @if (enveloppe()) {
          <details style="margin-top: 14px;">
            <summary>Enveloppe SOAP envoyée</summary>
            <pre class="xml">{{ enveloppe() }}</pre>
          </details>
        }
      </section>
    </div>
  `,
  styles: `
    .montants { display: grid; grid-template-columns: 1fr auto; gap: 8px; margin: 0; }
    .montants dt { color: var(--texte-secondaire); }
    .montants dd { margin: 0; text-align: right; }
  `
})
export class DroitsAssurance {
  private readonly soap = inject(DossierSoapService);

  protected identifiantPatient = '100000000001';
  protected matricule = '12345678/42';
  protected lettreCle = 'C';
  protected coefficient = 1;
  protected readonly resultat = signal<ResultatDroits | null>(null);
  protected readonly erreur = signal('');
  protected readonly enveloppe = signal('');
  protected readonly enCours = signal(false);

  protected readonly lettres = [
    { code: 'C', texte: 'consultation' }, { code: 'CS', texte: 'consultation spécialiste' },
    { code: 'V', texte: 'visite à domicile' }, { code: 'K', texte: 'acte de spécialité' },
    { code: 'Z', texte: 'radiologie' }, { code: 'B', texte: 'biologie' }
  ];
  protected readonly assures = [
    { id: '100000000001', matricule: '12345678/42' }, { id: '100000000002', matricule: '23456789/17' },
    { id: '100000000003', matricule: '34567890/05' }, { id: '100000000004', matricule: '45678901/33' }
  ];

  protected choisir(id: string, matricule: string): void {
    this.identifiantPatient = id;
    this.matricule = matricule;
  }

  protected verifier(): void {
    this.enCours.set(true);
    this.erreur.set('');
    this.resultat.set(null);
    this.soap.verifierDroits(this.identifiantPatient.trim(), this.matricule.trim(), this.lettreCle, this.coefficient).subscribe({
      next: r => {
        this.resultat.set(r);
        this.terminer();
      },
      error: e => {
        this.erreur.set(messageErreur(e));
        this.terminer();
      }
    });
  }

  private terminer(): void {
    this.enveloppe.set(this.soap.derniereEnveloppe);
    this.enCours.set(false);
  }

  protected motifs(codes: string[]): string {
    return codes.map(libelle).join(', ');
  }
}
