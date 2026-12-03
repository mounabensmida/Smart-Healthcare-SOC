import { Component, computed, inject } from '@angular/core';
import { Router, RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { Role } from '../core/models';

interface Lien { chemin: string; texte: string; exact?: boolean }

/** Menu de chaque rôle : un rôle ne voit que ses écrans. */
const MENUS: Record<Role, Lien[]> = {
  PATIENT: [
    { chemin: '/patient', texte: 'Accueil', exact: true },
    { chemin: '/patient/rendez-vous', texte: 'Rendez-vous' },
    { chemin: '/patient/ordonnances', texte: 'Ordonnances' },
    { chemin: '/patient/profil', texte: 'Profil' }
  ],
  MEDECIN: [
    { chemin: '/medecin', texte: 'Urgences', exact: true },
    { chemin: '/medecin/patients', texte: 'Patients' },
    { chemin: '/medecin/droits', texte: 'Droits assurance' }
  ],
  ADMINISTRATEUR: [
    { chemin: '/admin', texte: 'Supervision', exact: true },
    { chemin: '/admin/patients', texte: 'Patients' },
    { chemin: '/admin/journal', texte: 'Journal' },
    { chemin: '/admin/droits', texte: 'Droits assurance' }
  ]
};

const ROLES: Record<Role, string> = { PATIENT: 'Patient', MEDECIN: 'Médecin', ADMINISTRATEUR: 'Administrateur' };

@Component({
  selector: 'app-layout',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  template: `
    <div class="cadre">
      <nav class="menu" aria-label="Navigation principale">
        <div class="marque">
          <div class="nom">Smart Healthcare</div>
          <svg class="ecg" viewBox="0 0 160 18" aria-hidden="true">
            <polyline points="0,10 52,10 58,10 63,3 69,16 74,10 160,10" />
          </svg>
          <div class="espace-role">Espace {{ nomRole() }}</div>
        </div>
        <ul>
          @for (lien of liens(); track lien.chemin) {
            <li>
              <a [routerLink]="lien.chemin" routerLinkActive="actif"
                 [routerLinkActiveOptions]="{ exact: !!lien.exact }">{{ lien.texte }}</a>
            </li>
          }
        </ul>
        <div class="compte">
          <div class="identifiant">{{ auth.compte() }}</div>
          <button type="button" class="deconnexion" (click)="deconnexion()">Se déconnecter</button>
        </div>
      </nav>
      <main class="contenu">
        <router-outlet />
      </main>
    </div>
  `,
  styles: `
    .cadre { display: grid; grid-template-columns: 228px minmax(0, 1fr); min-height: 100vh; }
    .menu { background: var(--vert-fonce); color: var(--creme); display: flex; flex-direction: column; padding: 22px 0; }
    .marque { padding: 0 22px 18px; border-bottom: 1px solid #3f6656; }
    .nom { font-weight: 600; font-size: 16px; letter-spacing: 0.01em; }
    .ecg { width: 150px; height: 18px; margin: 6px 0 4px; display: block; }
    .ecg polyline { fill: none; stroke: var(--menthe); stroke-width: 1.3; }
    .espace-role { font-size: 12px; color: var(--menthe); }
    ul { list-style: none; margin: 16px 0; padding: 0; flex: 1; }
    li a { display: block; padding: 9px 22px; color: #d7e6dc; border-left: 3px solid transparent; }
    li a:hover { background: #38604f; text-decoration: none; color: var(--blanc); }
    li a.actif { border-left-color: var(--menthe); background: #38604f; color: var(--blanc); font-weight: 500; }
    .compte { padding: 14px 22px 0; border-top: 1px solid #3f6656; }
    .identifiant { font-size: 13px; color: var(--menthe); margin-bottom: 6px; }
    .deconnexion { font: inherit; background: none; border: 1px solid #6f9a88; color: var(--creme); border-radius: 6px;
      padding: 5px 12px; cursor: pointer; }
    .deconnexion:hover { background: #38604f; }
    .contenu { padding: 28px 36px; max-width: 1200px; width: 100%; }
    @media (max-width: 760px) {
      .cadre { grid-template-columns: minmax(0, 1fr); }
      .menu { padding: 14px 0; }
      ul { display: flex; flex-wrap: wrap; margin: 8px 0; }
      li a { border-left: none; border-bottom: 3px solid transparent; padding: 8px 14px; }
      li a.actif { border-bottom-color: var(--menthe); }
      .contenu { padding: 20px 16px; }
    }
  `
})
export class Layout {
  protected readonly auth = inject(AuthService);
  private readonly router = inject(Router);

  protected readonly liens = computed(() => {
    const role = this.auth.role();
    return role ? MENUS[role] : [];
  });
  protected readonly nomRole = computed(() => {
    const role = this.auth.role();
    return role ? ROLES[role].toLowerCase() : '';
  });

  protected deconnexion(): void {
    this.auth.deconnexion();
    this.router.navigate(['/connexion']);
  }
}
