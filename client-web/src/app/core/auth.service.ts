import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Observable, map } from 'rxjs';
import { Role } from './models';

interface Session {
  jeton: string;
  compte: string;
  role: Role;
  expiration: number;   // en millisecondes
}

const CLE = 'smart-healthcare-session';

/**
 * Connexion auprès d'auth-service (via la Gateway). Le jeton JWT est gardé pour la durée
 * de l'onglet (sessionStorage) ; le compte et le rôle sont lus dans le jeton lui-même.
 */
@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly session = signal<Session | null>(AuthService.lireSession());

  readonly connecte = computed(() => this.session() !== null);
  readonly compte = computed(() => this.session()?.compte ?? '');
  readonly role = computed(() => this.session()?.role ?? null);

  connexion(identifiant: string, motDePasse: string): Observable<Role> {
    return this.http.post<{ token: string }>('/api/auth/login', { identifiant, motDePasse }).pipe(
      map(reponse => {
        const session = AuthService.decoder(reponse.token);
        sessionStorage.setItem(CLE, JSON.stringify(session));
        this.session.set(session);
        return session.role;
      })
    );
  }

  deconnexion(): void {
    sessionStorage.removeItem(CLE);
    this.session.set(null);
  }

  jeton(): string | null {
    const session = this.session();
    if (session && session.expiration < Date.now()) {
      this.deconnexion();   // jeton expiré (1 heure)
      return null;
    }
    return session?.jeton ?? null;
  }

  /** Page d'accueil de chaque rôle. */
  accueil(role: Role | null = this.role()): string {
    switch (role) {
      case 'PATIENT': return '/patient';
      case 'MEDECIN': return '/medecin';
      case 'ADMINISTRATEUR': return '/admin';
      default: return '/connexion';
    }
  }

  /** Lit la partie centrale du JWT (base64url) : sub = compte, roles = rôle, exp = expiration. */
  static decoder(jeton: string): Session {
    const base64 = jeton.split('.')[1].replace(/-/g, '+').replace(/_/g, '/');
    const octets = Uint8Array.from(atob(base64), c => c.charCodeAt(0));
    const contenu = JSON.parse(new TextDecoder().decode(octets));
    return {
      jeton,
      compte: contenu.sub,
      role: (Array.isArray(contenu.roles) ? contenu.roles[0] : contenu.roles) as Role,
      expiration: contenu.exp * 1000
    };
  }

  private static lireSession(): Session | null {
    try {
      const texte = sessionStorage.getItem(CLE);
      return texte ? JSON.parse(texte) : null;
    } catch {
      return null;
    }
  }
}
