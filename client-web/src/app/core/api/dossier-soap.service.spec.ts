import { provideHttpClient } from '@angular/common/http';
import { HttpTestingController, provideHttpClientTesting } from '@angular/common/http/testing';
import { TestBed } from '@angular/core/testing';
import { ResultatDroits } from '../models';
import { DossierSoapService } from './dossier-soap.service';

describe('DossierSoapService', () => {
  let service: DossierSoapService;
  let http: HttpTestingController;

  beforeEach(() => {
    TestBed.configureTestingModule({ providers: [provideHttpClient(), provideHttpClientTesting()] });
    service = TestBed.inject(DossierSoapService);
    http = TestBed.inject(HttpTestingController);
  });

  it('envoie une enveloppe SOAP et lit la réponse XML', () => {
    let resultat: ResultatDroits | undefined;
    service.verifierDroits('100000000002', '23456789/17', 'C', 1).subscribe(r => (resultat = r));

    const requete = http.expectOne('/DossierPatientWS');
    expect(requete.request.headers.get('Content-Type')).toContain('text/xml');
    expect(requete.request.body).toContain('<ns:verifierDroitsCNAM>');
    expect(requete.request.body).toContain('<matriculeAssure>23456789/17</matriculeAssure>');
    requete.flush(`<S:Envelope xmlns:S="http://schemas.xmlsoap.org/soap/envelope/"><S:Body>
      <ns2:verifierDroitsCNAMResponse xmlns:ns2="http://ws.dossier.smarthealthcare.tn/"><return>
        <eligible>false</eligible><montantActe>35.0</montantActe><montantRembourse>0.0</montantRembourse>
        <motifs>DROITS_EXPIRES</motifs><priseEnCharge>CNAM-PUBLIQUE</priseEnCharge><taux>80.0</taux>
      </return></ns2:verifierDroitsCNAMResponse></S:Body></S:Envelope>`);

    expect(resultat?.eligible).toBe(false);
    expect(resultat?.motifs).toEqual(['DROITS_EXPIRES']);
    expect(resultat?.montantActe).toBe(35);
  });

  it('transforme une SOAP Fault en message lisible', () => {
    let message = '';
    service.consulterJournal('').subscribe({ error: (e: Error) => (message = e.message) });
    http.expectOne('/DossierPatientWS').flush(
      '<S:Envelope xmlns:S="http://schemas.xmlsoap.org/soap/envelope/"><S:Body><S:Fault><faultcode>S:Server</faultcode>'
        + '<faultstring>Le service Dossier Patient est momentanément indisponible</faultstring></S:Fault></S:Body></S:Envelope>',
      { status: 503, statusText: 'Service Unavailable' }
    );
    expect(message).toBe('Le service Dossier Patient est momentanément indisponible');
  });

  it('échappe les caractères spéciaux saisis', () => {
    service.verifierDroits('<script>', 'a&b', 'C', 1).subscribe();
    const corps = http.expectOne('/DossierPatientWS').request.body as string;
    expect(corps).toContain('&lt;script&gt;');
    expect(corps).toContain('a&amp;b');
  });
});
