import { Routes } from '@angular/router';
import { accueilGuard, roleGuard } from './core/role.guard';
import { Connexion } from './pages/connexion';
import { Layout } from './shared/layout';
import { AccueilPatient } from './pages/patient/accueil';
import { RendezVousPatient } from './pages/patient/rendez-vous';
import { OrdonnancesPatient } from './pages/patient/ordonnances';
import { ProfilPatient } from './pages/patient/profil';
import { Urgences } from './pages/medecin/urgences';
import { PatientsMedecin } from './pages/medecin/patients';
import { DossierPatient } from './pages/medecin/dossier';
import { DroitsAssurance } from './pages/droits';
import { Supervision } from './pages/admin/supervision';
import { PatientsAdmin } from './pages/admin/patients';
import { Journal } from './pages/admin/journal';

/** Un espace par rôle ; chaque espace est protégé par roleGuard. */
export const routes: Routes = [
  { path: 'connexion', component: Connexion, title: 'Connexion · Smart Healthcare' },
  {
    path: '',
    component: Layout,
    children: [
      { path: '', pathMatch: 'full', canActivate: [accueilGuard], children: [] },
      {
        path: 'patient',
        canActivate: [roleGuard('PATIENT')],
        children: [
          { path: '', component: AccueilPatient, title: 'Accueil · Smart Healthcare' },
          { path: 'rendez-vous', component: RendezVousPatient, title: 'Rendez-vous · Smart Healthcare' },
          { path: 'ordonnances', component: OrdonnancesPatient, title: 'Ordonnances · Smart Healthcare' },
          { path: 'profil', component: ProfilPatient, title: 'Profil · Smart Healthcare' }
        ]
      },
      {
        path: 'medecin',
        canActivate: [roleGuard('MEDECIN')],
        children: [
          { path: '', component: Urgences, title: 'Urgences · Smart Healthcare' },
          { path: 'patients', component: PatientsMedecin, title: 'Patients · Smart Healthcare' },
          { path: 'patients/:id', component: DossierPatient, title: 'Dossier patient · Smart Healthcare' },
          { path: 'droits', component: DroitsAssurance, title: 'Droits assurance · Smart Healthcare' }
        ]
      },
      {
        path: 'admin',
        canActivate: [roleGuard('ADMINISTRATEUR')],
        children: [
          { path: '', component: Supervision, title: 'Supervision · Smart Healthcare' },
          { path: 'patients', component: PatientsAdmin, title: 'Patients · Smart Healthcare' },
          { path: 'journal', component: Journal, title: 'Journal · Smart Healthcare' },
          { path: 'droits', component: DroitsAssurance, title: 'Droits assurance · Smart Healthcare' }
        ]
      }
    ]
  },
  { path: '**', redirectTo: '' }
];
