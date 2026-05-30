import { Routes } from '@angular/router';
import { HomeComponent } from './pages/home/home.component';
import { AnalysisComponent } from './pages/analysis/analysis.component';

export const routes: Routes = [
  { path: '', component: HomeComponent },
  { path: 'analysis/:symbol', component: AnalysisComponent },
  { path: '**', redirectTo: '' },
];
