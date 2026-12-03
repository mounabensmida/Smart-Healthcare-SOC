import { PriseEnCharge } from './models';
import { couverture, ilYA, interventions, suiviAmbulance, traceWorkflow } from './urgences';

const BASE: PriseEnCharge = {
  id: 1, identifiantPatient: '100000000002', typeAlerte: 'CHUTE', niveau: 'CRITIQUE', message: 'Chute détectée',
  droits: 'ELIGIBLE', motifsRefus: '', montantRembourse: 36, action: 'AMBULANCE', reference: 'AMBULANCE-1',
  ficheId: '1', etat: 'TERMINEE', erreurs: '', dateReception: '2026-12-03T10:00:00', dateFin: '2026-12-03T10:00:01',
  statutIntervention: 'ENVOYEE', interventionId: null, dateCloture: null
};

describe('Urgences', () => {
  it('regroupe les alertes rattachées sous leur intervention et met les interventions en cours en tête', () => {
    const cloturee = { ...BASE, id: 1, statutIntervention: 'CLOTUREE', dateReception: '2026-12-03T11:00:00' };
    const enCours = { ...BASE, id: 2, dateReception: '2026-12-03T09:00:00' };
    const rattachee = { ...BASE, id: 3, statutIntervention: 'RATTACHEE', interventionId: 2 };
    const file = interventions([cloturee, enCours, rattachee]);
    expect(file.map(i => i.pec.id)).toEqual([2, 1]);
    expect(file[0].associees.map(a => a.id)).toEqual([3]);
  });

  it('suit l\'ambulance étape par étape', () => {
    expect(suiviAmbulance({ ...BASE, statutIntervention: 'EN_ROUTE' }).atteinte).toBe(2);
    expect(suiviAmbulance({ ...BASE, statutIntervention: 'CLOTUREE' }).atteinte).toBe(4);
  });

  it('affiche le temps écoulé de façon lisible', () => {
    const t = new Date('2026-12-03T10:00:00').getTime();
    expect(ilYA('2026-12-03T10:00:00', t + 20_000)).toBe("à l'instant");
    expect(ilYA('2026-12-03T10:00:00', t + 4 * 60_000)).toBe('il y a 4 min');
    expect(ilYA('2026-12-03T10:00:00', t + 65 * 60_000)).toBe('il y a 1 h 05');
  });

  it('résume la couverture d\'assurance', () => {
    expect(couverture(BASE)).toBe('');
    expect(couverture({ ...BASE, droits: 'REFUSE', motifsRefus: 'DROITS_EXPIRES' })).toBe('Non couvert (droits expirés)');
  });

  it('trace les 4 étapes du workflow, en échec ou rattachées', () => {
    const echec = traceWorkflow({ ...BASE, droits: 'NON_VERIFIES', reference: 'ECHEC', statutIntervention: 'ECHEC' });
    expect(echec.map(e => e.etat)).toEqual(['ok', 'ko', 'ko', 'ok']);
    const rattachee = traceWorkflow({ ...BASE, statutIntervention: 'RATTACHEE', interventionId: 7 });
    expect(rattachee[1].resultat).toContain('n° 7');
    expect(rattachee[2].etat).toBe('neutre');
  });
});
