import { Component, DestroyRef, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { messageErreur } from '../core/erreurs';

/** Messages présentés à gauche de la page de connexion (défilent automatiquement). */
const MESSAGES = [
  { titre: 'Suivi à domicile, en continu', texte: 'Les constantes vitales des patients arrivent en direct et sont analysées à chaque mesure.' },
  { titre: 'Une alerte, une réponse', texte: 'Une situation critique déclenche aussitôt l\'ambulance ou un rendez-vous d\'urgence.' },
  { titre: 'Le dossier au bon moment', texte: 'Médecins et soignants partagent un dossier à jour : soins, traitements et couverture.' }
];

@Component({
  selector: 'app-connexion',
  imports: [FormsModule],
  template: `
    <div class="ecran">
      <section class="presentation" (mousemove)="suivre($event)" (mouseleave)="decalage.set([0, 0])">
        <div class="photo" [style.transform]="'scale(1.08) translate(' + decalage()[0] + 'px, ' + decalage()[1] + 'px)'"></div>
        <div class="voile"></div>

        <div class="contenu">
          <div class="marque">
            <svg class="logo" viewBox="0 0 32 32" aria-hidden="true">
              <rect x="1" y="1" width="30" height="30" rx="8" />
              <polyline points="5,17 11,17 14,10 18,24 21,17 27,17" />
            </svg>
            <span>Smart Healthcare</span>
          </div>

          <div class="bas">
            <svg class="trace" viewBox="0 0 600 60" preserveAspectRatio="none" aria-hidden="true">
              <path d="M0,34 H120 l8,-6 l8,6 H170 l6,10 l10,-40 l10,48 l7,-18 H260 l10,-8 l12,8 H360 l8,-6 l8,6
                       H410 l6,10 l10,-40 l10,48 l7,-18 H500 l10,-8 l12,8 H600" />
            </svg>

            <div class="carrousel" aria-live="polite">
              @for (m of messages; track m.titre; let n = $index) {
                @if (n === courant()) {
                  <div class="message-cle">
                    <h2>{{ m.titre }}</h2>
                    <p>{{ m.texte }}</p>
                  </div>
                }
              }
            </div>
            <div class="points" role="tablist" aria-label="Messages">
              @for (m of messages; track m.titre; let n = $index) {
                <button type="button" role="tab" [class.actif]="n === courant()" [attr.aria-selected]="n === courant()"
                        [attr.aria-label]="m.titre" (click)="aller(n)"></button>
              }
            </div>
          </div>
        </div>

        <div class="vitaux" aria-hidden="true">
          <div class="vitaux-haut"><span class="pastille"></span>Démonstration · capteur à domicile</div>
          <div class="vitaux-valeurs">
            <div><span class="grand">{{ fc() }}</span><span class="unite">bpm</span></div>
            <div><span class="grand">{{ spo2() }}</span><span class="unite">% SpO2</span></div>
          </div>
          <svg viewBox="0 0 120 26" preserveAspectRatio="none" class="mini">
            <polyline [attr.points]="historique()" />
          </svg>
        </div>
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

    .presentation { position: relative; overflow: hidden; color: var(--blanc); background: var(--vert-fonce); }
    .photo { position: absolute; inset: 0; background: url('/images/consultation.webp') center / cover no-repeat;
      transition: transform 0.6s ease-out; animation: apparition 1.2s ease-out; }
    @keyframes apparition { from { opacity: 0; } to { opacity: 1; } }
    .voile { position: absolute; inset: 0;
      background: linear-gradient(180deg, rgba(31, 58, 48, 0.55) 0%, rgba(31, 58, 48, 0.15) 35%, rgba(31, 58, 48, 0.88) 78%, #1f3a30 100%),
                  linear-gradient(90deg, rgba(47, 82, 69, 0.35), rgba(47, 82, 69, 0)); }
    .contenu { position: relative; height: 100%; display: flex; flex-direction: column; justify-content: space-between; padding: 40px 48px; }

    .marque { display: flex; align-items: center; gap: 12px; font-size: 22px; font-weight: 600; letter-spacing: -0.01em; }
    .logo { width: 34px; height: 34px; }
    .logo rect { fill: rgba(255, 255, 255, 0.14); stroke: rgba(255, 255, 255, 0.5); }
    .logo polyline { fill: none; stroke: var(--blanc); stroke-width: 2.2; stroke-linejoin: round; stroke-linecap: round; }

    .trace { width: 100%; max-width: 520px; height: 46px; display: block; margin-bottom: 18px; }
    .trace path { fill: none; stroke: var(--menthe); stroke-width: 2; stroke-linejoin: round;
      stroke-dasharray: 1400; stroke-dashoffset: 1400; animation: ecrire 4s linear infinite; }
    @keyframes ecrire { 0% { stroke-dashoffset: 1400; opacity: 1; } 75% { stroke-dashoffset: 0; opacity: 1; } 100% { stroke-dashoffset: 0; opacity: 0; } }

    .carrousel { min-height: 104px; max-width: 480px; }
    .message-cle { animation: entree 0.6s ease-out; }
    .message-cle h2 { color: var(--blanc); font-size: 28px; line-height: 1.2; margin-bottom: 8px; }
    .message-cle p { color: #d7e6dc; font-size: 15.5px; margin: 0; }
    @keyframes entree { from { opacity: 0; transform: translateY(10px); } to { opacity: 1; transform: none; } }
    .points { display: flex; gap: 8px; margin-top: 20px; }
    .points button { width: 8px; height: 8px; border-radius: 4px; border: none; padding: 0; cursor: pointer;
      background: rgba(255, 255, 255, 0.4); transition: width 0.3s, background 0.3s; }
    .points button.actif { width: 28px; background: var(--menthe); }

    .vitaux { position: absolute; top: 112px; right: 40px; width: 210px; padding: 12px 14px; border-radius: 12px;
      background: rgba(255, 255, 255, 0.14); border: 1px solid rgba(255, 255, 255, 0.28);
      backdrop-filter: blur(10px); -webkit-backdrop-filter: blur(10px); animation: flotte 6s ease-in-out infinite; }
    @keyframes flotte { 50% { transform: translateY(-8px); } }
    .vitaux-haut { font-size: 11px; color: #e9f5ee; display: flex; align-items: center; gap: 6px; }
    .pastille { width: 7px; height: 7px; border-radius: 50%; background: var(--menthe); animation: clignote 1.4s infinite; }
    @keyframes clignote { 50% { opacity: 0.25; } }
    .vitaux-valeurs { display: flex; justify-content: space-between; margin: 6px 0 4px; }
    .grand { font-size: 26px; font-weight: 600; font-variant-numeric: tabular-nums; }
    .unite { font-size: 11px; color: #d7e6dc; margin-left: 3px; }
    .mini { width: 100%; height: 26px; display: block; }
    .mini polyline { fill: none; stroke: var(--menthe); stroke-width: 1.6; vector-effect: non-scaling-stroke; stroke-linejoin: round; }

    .panneau { display: flex; flex-direction: column; justify-content: center; padding: 48px; gap: 32px; }
    .formulaire-connexion { display: flex; flex-direction: column; gap: 14px; max-width: 360px; width: 100%; }
    .formulaire-connexion .btn { margin-top: 6px; padding: 9px; }
    .demo { max-width: 360px; border-top: 1px solid var(--bordure); padding-top: 16px; }
    .demo-titre { font-size: 12.5px; font-weight: 600; color: var(--vert-fonce); margin-bottom: 4px; }
    .demo .btn-discret { padding: 3px 6px; }

    @media (max-width: 860px) {
      .ecran { grid-template-columns: minmax(0, 1fr); }
      .presentation { min-height: 360px; }
      .contenu { padding: 28px 24px; }
      .vitaux { display: none; }
      .panneau { padding: 32px 24px; }
    }
    @media (prefers-reduced-motion: reduce) {
      .photo, .trace path, .vitaux, .pastille, .message-cle { animation: none; }
      .trace path { stroke-dashoffset: 0; }
      .photo { transition: none; }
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

  protected readonly messages = MESSAGES;
  protected readonly courant = signal(0);
  protected readonly decalage = signal<[number, number]>([0, 0]);

  // Carte « démonstration » : valeurs fictives qui varient doucement (aucun appel au serveur avant connexion)
  protected readonly fc = signal(74);
  protected readonly spo2 = signal(97);
  private valeurs = [74, 75, 73, 76, 74, 72, 75, 77, 75, 74];
  protected readonly historique = signal(this.tracer());

  constructor() {
    const carrousel = setInterval(() => this.courant.set((this.courant() + 1) % MESSAGES.length), 6000);
    const mesure = setInterval(() => this.mesurer(), 1500);
    inject(DestroyRef).onDestroy(() => {
      clearInterval(carrousel);
      clearInterval(mesure);
    });
  }

  protected aller(n: number): void {
    this.courant.set(n);
  }

  /** Léger effet de profondeur : la photo suit le pointeur (quelques pixels). */
  protected suivre(e: MouseEvent): void {
    const zone = (e.currentTarget as HTMLElement).getBoundingClientRect();
    const x = (e.clientX - zone.left) / zone.width - 0.5;
    const y = (e.clientY - zone.top) / zone.height - 0.5;
    this.decalage.set([Math.round(-x * 16), Math.round(-y * 12)]);
  }

  private mesurer(): void {
    const fc = Math.max(64, Math.min(86, this.fc() + Math.round(Math.random() * 4 - 2)));
    this.fc.set(fc);
    this.spo2.set(Math.random() < 0.8 ? this.spo2() : Math.max(95, Math.min(99, this.spo2() + (Math.random() < 0.5 ? -1 : 1))));
    this.valeurs = [...this.valeurs.slice(1), fc];
    this.historique.set(this.tracer());
  }

  private tracer(): string {
    const min = Math.min(...this.valeurs) - 2;
    const max = Math.max(...this.valeurs) + 2;
    return this.valeurs.map((v, i) => `${((i * 120) / (this.valeurs.length - 1)).toFixed(1)},${(24 - ((v - min) * 22) / (max - min)).toFixed(1)}`).join(' ');
  }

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
