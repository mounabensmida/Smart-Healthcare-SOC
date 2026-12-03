import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { AuthService } from './auth.service';

/** Fabrique un faux JWT (non signé) avec le contenu voulu, comme ceux d'auth-service. */
function faux(contenu: object): string {
  const base64 = btoa(JSON.stringify(contenu)).replace(/\+/g, '-').replace(/\//g, '_').replace(/=+$/, '');
  return `entete.${base64}.signature`;
}

describe('AuthService', () => {
  let service: AuthService;
  let http: HttpTestingController;

  beforeEach(() => {
    sessionStorage.clear();
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(AuthService);
    http = TestBed.inject(HttpTestingController);
  });

  it('lit le compte, le rôle et l\'expiration dans le jeton', () => {
    const session = AuthService.decoder(faux({ sub: 'medecin01', roles: ['MEDECIN'], exp: 2000000000 }));
    expect(session.compte).toBe('medecin01');
    expect(session.role).toBe('MEDECIN');
    expect(session.expiration).toBe(2000000000000);
  });

  it('se connecte puis renvoie la page d\'accueil du rôle', () => {
    let role = '';
    service.connexion('patient01', 'Demo2026!').subscribe(r => (role = r));
    const requete = http.expectOne('/api/auth/login');
    expect(requete.request.body).toEqual({ identifiant: 'patient01', motDePasse: 'Demo2026!' });
    requete.flush({ token: faux({ sub: 'patient01', roles: ['PATIENT'], exp: 2000000000 }) });

    expect(role).toBe('PATIENT');
    expect(service.connecte()).toBe(true);
    expect(service.accueil()).toBe('/patient');
  });

  it('oublie un jeton expiré', () => {
    service.connexion('admin01', 'Demo2026!').subscribe();
    http.expectOne('/api/auth/login').flush({ token: faux({ sub: 'admin01', roles: ['ADMINISTRATEUR'], exp: 1 }) });
    expect(service.jeton()).toBeNull();
    expect(service.connecte()).toBe(false);
  });
});
