import { TestBed } from '@angular/core/testing';
import { PriseEnCharge } from '../core/models';
import { Parcours } from './parcours';

const BASE: PriseEnCharge = {
  id: 1, identifiantPatient: '100000000002', typeAlerte: 'CHUTE', niveau: 'CRITIQUE', message: 'Chute détectée',
  droits: 'ELIGIBLE', motifsRefus: '', montantRembourse: 36, action: 'AMBULANCE', reference: 'AMBULANCE-1',
  ficheId: '1', etat: 'TERMINEE', erreurs: '', dateReception: '2026-11-29T20:00:00'
};

async function afficher(pec: PriseEnCharge): Promise<HTMLElement> {
  const fixture = TestBed.createComponent(Parcours);
  fixture.componentRef.setInput('pec', pec);
  await fixture.whenStable();
  return fixture.nativeElement as HTMLElement;
}

describe('Parcours', () => {
  it('affiche les 4 étapes gRPC, SOAP, REST et GraphQL', async () => {
    const el = await afficher(BASE);
    const etapes = Array.from(el.querySelectorAll('.etape')).map(e => e.textContent?.trim());
    expect(etapes).toEqual(['gRPC : alerte reçue', 'SOAP : droits éligibles', 'REST : ambulance AMBULANCE-1',
      'GraphQL : fiche publiée']);
    expect(el.querySelectorAll('.etape.ko').length).toBe(0);
  });

  it('marque en rouge les étapes en échec, avec un libellé', async () => {
    const el = await afficher({ ...BASE, droits: 'NON_VERIFIES', reference: 'ECHEC', etat: 'PARTIELLE' });
    const enEchec = Array.from(el.querySelectorAll('.etape.ko')).map(e => e.textContent?.trim());
    expect(enEchec).toEqual(['SOAP : non vérifiés', 'REST : échec']);
  });
});
