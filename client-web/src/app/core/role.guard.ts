import { inject } from '@angular/core';
import { CanActivateFn, Router } from '@angular/router';
import { AuthService } from './auth.service';
import { Role } from './models';

/** Chaque rôle n'accède qu'à ses écrans ; sinon, retour à sa propre page d'accueil. */
export function roleGuard(role: Role): CanActivateFn {
  return () => {
    const auth = inject(AuthService);
    const router = inject(Router);
    if (!auth.jeton()) {
      return router.parseUrl('/connexion');
    }
    return auth.role() === role ? true : router.parseUrl(auth.accueil());
  };
}

/** Adresse « / » : redirige vers l'accueil du rôle connecté. */
export const accueilGuard: CanActivateFn = () => {
  const auth = inject(AuthService);
  return inject(Router).parseUrl(auth.jeton() ? auth.accueil() : '/connexion');
};
