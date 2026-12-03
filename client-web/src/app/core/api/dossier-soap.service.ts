import { HttpClient, HttpErrorResponse } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable, catchError, map, throwError } from 'rxjs';
import { OperationJournal, ResultatDroits } from '../models';

const NAMESPACE = 'http://ws.dossier.smarthealthcare.tn/';

/**
 * Service SOAP « Dossier patient et assurance », appelé depuis le navigateur via la Gateway.
 * Le client construit l'enveloppe XML (comme SoapUI) et lit la réponse avec DOMParser.
 */
@Injectable({ providedIn: 'root' })
export class DossierSoapService {
  private readonly http = inject(HttpClient);

  /** Dernière enveloppe envoyée (affichée à l'écran pour la démonstration). */
  derniereEnveloppe = '';

  verifierDroits(identifiantPatient: string, matricule: string, lettreCle: string, coefficient: number) {
    const corps = `<ns:verifierDroitsCNAM>
      <identifiantPatient>${xml(identifiantPatient)}</identifiantPatient>
      <matriculeAssure>${xml(matricule)}</matriculeAssure>
      <lettreCle>${xml(lettreCle)}</lettreCle>
      <coefficient>${coefficient}</coefficient>
    </ns:verifierDroitsCNAM>`;
    return this.appeler(corps).pipe(map(doc => {
      const r = doc.getElementsByTagName('return')[0];
      return {
        eligible: texte(r, 'eligible') === 'true',
        priseEnCharge: texte(r, 'priseEnCharge'),
        montantActe: Number(texte(r, 'montantActe')),
        taux: Number(texte(r, 'taux')),
        montantRembourse: Number(texte(r, 'montantRembourse')),
        motifs: Array.from(r.getElementsByTagName('motifs')).map(m => m.textContent ?? '')
      } as ResultatDroits;
    }));
  }

  /** Journal de traçabilité ; sans utilisateur, toutes les opérations. */
  consulterJournal(utilisateur: string) {
    const corps = `<ns:consulterJournal><utilisateur>${xml(utilisateur)}</utilisateur></ns:consulterJournal>`;
    return this.appeler(corps).pipe(map(doc =>
      Array.from(doc.getElementsByTagName('return')).map(r => ({
        dateOperation: texte(r, 'dateOperation'),
        utilisateur: texte(r, 'utilisateur'),
        type: texte(r, 'type'),
        reference: texte(r, 'reference')
      }) as OperationJournal)
    ));
  }

  private appeler(corps: string): Observable<Document> {
    this.derniereEnveloppe = `<S:Envelope xmlns:S="http://schemas.xmlsoap.org/soap/envelope/" xmlns:ns="${NAMESPACE}">
  <S:Body>
    ${corps}
  </S:Body>
</S:Envelope>`;
    return this.http.post('/DossierPatientWS', this.derniereEnveloppe, {
      headers: { 'Content-Type': 'text/xml; charset=utf-8' },
      responseType: 'text'
    }).pipe(
      map(reponse => new DOMParser().parseFromString(reponse, 'text/xml')),
      catchError((erreur: HttpErrorResponse) => {
        // une SOAP Fault arrive avec le statut 500 (ou 503 pour le repli de la Gateway) : on lit faultstring
        const faute = typeof erreur.error === 'string'
          ? new DOMParser().parseFromString(erreur.error, 'text/xml').getElementsByTagName('faultstring')[0]
          : undefined;
        return throwError(() => faute?.textContent ? new Error(faute.textContent) : erreur);
      })
    );
  }
}

function texte(parent: Element | undefined, balise: string): string {
  return parent?.getElementsByTagName(balise)[0]?.textContent ?? '';
}

/** Échappe les caractères spéciaux XML des valeurs saisies. */
function xml(valeur: string): string {
  return valeur.replace(/&/g, '&amp;').replace(/</g, '&lt;').replace(/>/g, '&gt;');
}
