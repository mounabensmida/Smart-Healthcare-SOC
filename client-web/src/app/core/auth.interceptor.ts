import { HttpErrorResponse, HttpInterceptorFn } from '@angular/common/http';
import { inject } from '@angular/core';
import { Router } from '@angular/router';
import { catchError, throwError } from 'rxjs';
import { AuthService } from './auth.service';

/**
 * Ajoute « Authorization: Bearer <jeton> » à chaque appel de la Gateway.
 * Un 401 (jeton absent ou expiré) ramène à la page de connexion.
 */
export const authInterceptor: HttpInterceptorFn = (requete, suivant) => {
  const auth = inject(AuthService);
  const router = inject(Router);
  const jeton = auth.jeton();
  const avecJeton = jeton && !requete.url.startsWith('/api/auth/')
    ? requete.clone({ setHeaders: { Authorization: `Bearer ${jeton}` } })
    : requete;

  return suivant(avecJeton).pipe(
    catchError((erreur: HttpErrorResponse) => {
      if (erreur.status === 401 && !requete.url.startsWith('/api/auth/')) {
        auth.deconnexion();
        router.navigate(['/connexion']);
      }
      return throwError(() => erreur);
    })
  );
};
