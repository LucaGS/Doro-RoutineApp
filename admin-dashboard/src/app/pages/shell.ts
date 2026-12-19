import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';

@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <aside>
      <div class="brand">Dorroo <span>Admin</span></div>
      <nav>
        @for (item of nav; track item.path) {
          <a [routerLink]="item.path" routerLinkActive="active">{{ item.label }}</a>
        }
      </nav>
      <div class="me">
        <div class="small muted">{{ auth.email() }}</div>
        <button class="link small" (click)="auth.logout()">Abmelden</button>
      </div>
    </aside>
    <main><router-outlet /></main>
  `,
  styles: `
    :host { display: grid; grid-template-columns: 220px 1fr; min-height: 100vh; }
    aside { background: var(--surface); border-right: 1px solid var(--border); padding: 20px 14px; display: flex; flex-direction: column; gap: 18px; position: sticky; top: 0; height: 100vh; }
    .brand { font-size: 18px; font-weight: 700; padding: 0 8px; }
    .brand span { color: var(--accent); }
    nav { display: flex; flex-direction: column; gap: 2px; flex: 1; }
    nav a { padding: 8px 10px; border-radius: 8px; color: var(--text-1); text-decoration: none; }
    nav a:hover { background: var(--bg); }
    nav a.active { background: var(--accent-weak); color: #0b4f49; font-weight: 600; }
    .me { padding: 0 8px; display: flex; flex-direction: column; gap: 4px; align-items: flex-start; }
    main { padding: 28px 32px; min-width: 0; max-width: 1280px; }
    @media (max-width: 800px) {
      :host { grid-template-columns: 1fr; }
      aside { position: static; height: auto; }
      nav { flex-direction: row; flex-wrap: wrap; }
      main { padding: 18px 14px; }
    }
  `,
})
export class Shell {
  protected readonly auth = inject(AuthService);
  protected readonly nav = [
    { path: '/overview', label: 'Übersicht' },
    { path: '/users', label: 'Benutzer' },
    { path: '/monetization', label: 'Monetarisierung' },
    { path: '/promo-codes', label: 'Gutscheincodes' },
    { path: '/campaigns', label: 'Push-Kampagnen' },
    { path: '/analytics', label: 'Nutzung & Retention' },
    { path: '/settings', label: 'Einstellungen' },
    { path: '/audit', label: 'Protokoll' },
  ];
}
