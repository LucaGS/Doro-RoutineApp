import { Routes } from '@angular/router';
import { authGuard } from './core/auth.guard';

export const routes: Routes = [
  { path: 'login', loadComponent: () => import('./pages/login').then((m) => m.LoginPage), title: 'Anmelden · Dorroo Admin' },
  {
    path: '',
    canActivate: [authGuard],
    loadComponent: () => import('./pages/shell').then((m) => m.Shell),
    children: [
      { path: '', pathMatch: 'full', redirectTo: 'overview' },
      { path: 'overview', loadComponent: () => import('./pages/overview').then((m) => m.OverviewPage), title: 'Übersicht · Dorroo Admin' },
      { path: 'users', loadComponent: () => import('./pages/users').then((m) => m.UsersPage), title: 'Benutzer · Dorroo Admin' },
      { path: 'users/:id', loadComponent: () => import('./pages/user-detail').then((m) => m.UserDetailPage), title: 'Benutzer · Dorroo Admin' },
      { path: 'monetization', loadComponent: () => import('./pages/monetization').then((m) => m.MonetizationPage), title: 'Monetarisierung · Dorroo Admin' },
      { path: 'promo-codes', loadComponent: () => import('./pages/promo-codes').then((m) => m.PromoCodesPage), title: 'Gutscheine · Dorroo Admin' },
      { path: 'campaigns', loadComponent: () => import('./pages/campaigns').then((m) => m.CampaignsPage), title: 'Push-Kampagnen · Dorroo Admin' },
      { path: 'analytics', loadComponent: () => import('./pages/analytics').then((m) => m.AnalyticsPage), title: 'Nutzung · Dorroo Admin' },
      { path: 'settings', loadComponent: () => import('./pages/settings').then((m) => m.SettingsPage), title: 'Einstellungen · Dorroo Admin' },
      { path: 'audit', loadComponent: () => import('./pages/audit').then((m) => m.AuditPage), title: 'Protokoll · Dorroo Admin' },
    ],
  },
  { path: '**', redirectTo: '' },
];
