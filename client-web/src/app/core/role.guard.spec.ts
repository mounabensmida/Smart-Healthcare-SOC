import { provideHttpClient } from '@angular/common/http';
import { TestBed } from '@angular/core/testing';
import { ActivatedRouteSnapshot, RouterStateSnapshot, UrlTree, provideRouter } from '@angular/router';
import { AuthService } from './auth.service';
import { roleGuard } from './role.guard';

function connecter(role: string): void {
  const contenu = btoa(JSON.stringify({ sub: 'test', roles: [role], exp: 2000000000 }));
  const jeton = `e.${contenu}.s`;
  sessionStorage.setItem('smart-healthcare-session', JSON.stringify(AuthService.decoder(jeton)));
}

function executer(role: 'PATIENT' | 'MEDECIN' | 'ADMINISTRATEUR'): boolean | UrlTree {
  return TestBed.runInInjectionContext(() =>
    roleGuard(role)({} as ActivatedRouteSnapshot, {} as RouterStateSnapshot)) as boolean | UrlTree;
}

describe('roleGuard', () => {
  beforeEach(() => sessionStorage.clear());

  function configurer(): void {
    TestBed.configureTestingModule({ providers: [provideRouter([]), provideHttpClient()] });
  }

  it('sans connexion : renvoie vers la page de connexion', () => {
    configurer();
    expect(executer('MEDECIN').toString()).toBe('/connexion');
  });

  it('un patient ne peut pas ouvrir l\'espace médecin', () => {
    connecter('PATIENT');
    configurer();
    expect(executer('MEDECIN').toString()).toBe('/patient');
  });

  it('un médecin accède à son espace', () => {
    connecter('MEDECIN');
    configurer();
    expect(executer('MEDECIN')).toBe(true);
  });
});
