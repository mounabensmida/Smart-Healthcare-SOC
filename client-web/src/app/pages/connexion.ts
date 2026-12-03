import { Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { messageErreur } from '../core/erreurs';

@Component({
  selector: 'app-connexion',
  imports: [FormsModule],
  template: `
    <div class="ecran">
      <section class="presentation">
        <div class="nom">Smart Healthcare</div>
        <svg class="ecg" viewBox="0 0 320 40" aria-hidden="true">
          <polyline points="0,22 110,22 122,22 132,6 144,36 154,22 210,22 216,22 222,14 228,28 234,22 320,22" />
        </svg>
        <p class="accroche">Plateforme d'hôpital connecté et de suivi de santé à domicile.</p>
        <dl class="services">
          <div><dt>SOAP</dt><dd>Dossier patient et assurance</dd></div>
          <div><dt>REST</dt><dd>Portail patient et rendez-vous</dd></div>
          <div><dt>GraphQL</dt><dd>Tableau de bord médical</dd></div>
          <div><dt>gRPC</dt><dd>Télémétrie et alertes temps réel</dd></div>
        </dl>
      </section>

      <section class="panneau">
        <form class="formulaire-connexion" (ngSubmit)="connexion()">
          <h1>Connexion</h1>
          <p class="sous-titre">Accédez à votre espace patient, médecin ou administrateur.</p>

          @if (erreur()) {
            <div class="message message-critique" role="alert">{{ erreur() }}</div>
          }

          <div class="champ">
            <label for="identifiant">Identifiant</label>
            <input id="identifiant" name="identifiant" [(ngModel)]="identifiant" autocomplete="username" required>
          </div>
          <div class="champ">
            <label for="motDePasse">Mot de passe</label>
            <input id="motDePasse" name="motDePasse" type="password" [(ngModel)]="motDePasse"
                   autocomplete="current-password" required>
          </div>
          <button class="btn btn-principal" type="submit" [disabled]="enCours()">
            {{ enCours() ? 'Connexion…' : 'Se connecter' }}
          </button>
        </form>

        <div class="demo">
          <div class="demo-titre">Comptes de démonstration (données fictives)</div>
          <div class="ligne">
            @for (compte of comptes; track compte) {
              <button type="button" class="btn btn-discret" (click)="identifiant = compte">{{ compte }}</button>
            }
          </div>
          <div class="sous-titre">Mot de passe commun : Demo2026!</div>
        </div>
      </section>
    </div>
  `,
  styles: `
    .ecran { display: grid; grid-template-columns: minmax(0, 5fr) minmax(0, 4fr); min-height: 100vh; }
    .presentation { background: var(--vert-fonce); color: var(--creme); padding: 64px 56px; display: flex; flex-direction: column; justify-content: center; }
    .nom { font-size: 28px; font-weight: 600; letter-spacing: -0.01em; }
    .ecg { width: 320px; max-width: 100%; height: 40px; margin: 14px 0 18px; }
    .ecg polyline { fill: none; stroke: var(--menthe); stroke-width: 1.6; }
    .accroche { font-size: 16px; color: #d7e6dc; max-width: 420px; margin-bottom: 36px; }
    .services { margin: 0; display: grid; gap: 12px; max-width: 420px; }
    .services div { display: grid; grid-template-columns: 84px 1fr; border-top: 1px solid #3f6656; padding-top: 10px; }
    .services dt { color: var(--menthe); font-weight: 600; }
    .services dd { margin: 0; color: #d7e6dc; }
    .panneau { display: flex; flex-direction: column; justify-content: center; padding: 48px; gap: 32px; }
    .formulaire-connexion { display: flex; flex-direction: column; gap: 14px; max-width: 360px; width: 100%; }
    .formulaire-connexion .btn { margin-top: 6px; padding: 9px; }
    .demo { max-width: 360px; border-top: 1px solid var(--bordure); padding-top: 16px; }
    .demo-titre { font-size: 12.5px; font-weight: 600; color: var(--vert-fonce); margin-bottom: 4px; }
    .demo .btn-discret { padding: 3px 6px; }
    @media (max-width: 860px) {
      .ecran { grid-template-columns: minmax(0, 1fr); }
      .presentation { padding: 32px 24px; }
      .panneau { padding: 32px 24px; }
    }
  `
})
export class Connexion {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected identifiant = '';
  protected motDePasse = '';
  protected readonly enCours = signal(false);
  protected readonly erreur = signal('');
  protected readonly comptes = ['patient01', 'medecin01', 'admin01'];

  protected connexion(): void {
    if (!this.identifiant || !this.motDePasse) {
      this.erreur.set('Saisissez votre identifiant et votre mot de passe.');
      return;
    }
    this.enCours.set(true);
    this.erreur.set('');
    this.auth.connexion(this.identifiant, this.motDePasse).subscribe({
      next: role => this.router.navigateByUrl(this.auth.accueil(role)),
      error: e => {
        this.erreur.set(messageErreur(e));
        this.enCours.set(false);
      }
    });
  }
}
