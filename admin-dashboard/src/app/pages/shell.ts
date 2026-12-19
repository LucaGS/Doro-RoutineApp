import { ChangeDetectionStrategy, Component, inject } from '@angular/core';
import { RouterLink, RouterLinkActive, RouterOutlet } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { Logo } from '../shared/logo';

@Component({
  selector: 'app-shell',
  imports: [RouterOutlet, RouterLink, RouterLinkActive, Logo],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <aside>
      <a class="brand" routerLink="/overview">
        <app-logo />
        <span><strong>Dorroo</strong><small>Admin</small></span>
      </a>
      <nav aria-label="Bereiche">
        @for (group of nav; track group.title) {
          <div class="group">
            <div class="group-title">{{ group.title }}</div>
            @for (item of group.items; track item.path) {
              <a [routerLink]="item.path" routerLinkActive="active" ariaCurrentWhenActive="page">{{ item.label }}</a>
            }
          </div>
        }
      </nav>
      <div class="me">
        <span class="email" [title]="auth.email()">{{ auth.email() }}</span>
        <button class="logout" (click)="auth.logout()">Abmelden</button>
      </div>
    </aside>
    <main><router-outlet /></main>
  `,
  styles: `
    :host { display: grid; grid-template-columns: 236px minmax(0, 1fr); min-height: 100vh; }
    aside {
      background: var(--pine); color: var(--pine-text); padding: 22px 14px 18px;
      display: flex; flex-direction: column; gap: 26px; position: sticky; top: 0; height: 100vh; overflow-y: auto;
    }
    .brand { display: flex; align-items: center; gap: 11px; padding: 0 8px; color: #fff; text-decoration: none; }
    .brand span { display: flex; flex-direction: column; line-height: 1.05; }
    .brand strong { font-family: var(--font-display); font-size: 21px; font-weight: 700; letter-spacing: -0.02em; }
    .brand small { font-size: 13px; color: var(--pine-muted); }
    nav { display: flex; flex-direction: column; gap: 18px; flex: 1; }
    .group { display: flex; flex-direction: column; gap: 1px; }
    .group-title { font-size: 12px; color: var(--pine-muted); padding: 0 10px 5px; }
    nav a {
      position: relative; padding: 7px 10px; border-radius: 8px; color: var(--pine-text); text-decoration: none; font-size: 15px;
    }
    nav a:hover { background: var(--pine-2); color: #fff; }
    nav a.active { background: var(--pine-2); color: #fff; font-weight: 600; }
    nav a.active::before {
      content: ''; position: absolute; left: -14px; top: 7px; bottom: 7px; width: 4px; border-radius: 0 3px 3px 0; background: var(--marigold);
    }
    nav a:focus-visible, .brand:focus-visible, .logout:focus-visible { outline: 2px solid var(--marigold); outline-offset: 2px; }
    .me { display: flex; flex-direction: column; gap: 6px; align-items: flex-start; padding: 14px 10px 0; border-top: 1px solid var(--pine-2); }
    .email { font-size: 13px; color: var(--pine-muted); max-width: 100%; overflow: hidden; text-overflow: ellipsis; white-space: nowrap; }
    .logout { background: none; border: 1px solid var(--pine-2); color: var(--pine-text); font-size: 13px; padding: 4px 10px; }
    .logout:hover { background: var(--pine-2); border-color: var(--pine-muted); color: #fff; }
    main { padding: 32px 40px 48px; min-width: 0; max-width: 1320px; width: 100%; }
    @media (max-width: 860px) {
      :host { grid-template-columns: minmax(0, 1fr); }
      aside { position: static; height: auto; gap: 14px; padding: 14px 14px 10px; }
      nav { flex-direction: row; gap: 4px; overflow-x: auto; flex-wrap: nowrap; margin: 0 -14px; padding: 0 14px 4px; }
      .group { flex-direction: row; gap: 4px; }
      .group-title { display: none; }
      nav a { white-space: nowrap; }
      nav a.active::before { display: none; }
      .me { flex-direction: row; align-items: center; justify-content: space-between; width: 100%; padding: 10px 8px 0; }
      main { padding: 22px 16px 40px; }
    }
  `,
})
export class Shell {
  protected readonly auth = inject(AuthService);
  protected readonly nav = [
    {
      title: 'Zahlen',
      items: [
        { path: '/overview', label: 'Übersicht' },
        { path: '/analytics', label: 'Nutzung & Retention' },
      ],
    },
    {
      title: 'Menschen',
      items: [
        { path: '/users', label: 'Benutzer' },
        { path: '/campaigns', label: 'Push-Kampagnen' },
      ],
    },
    {
      title: 'Geld',
      items: [
        { path: '/monetization', label: 'Monetarisierung' },
        { path: '/promo-codes', label: 'Gutscheincodes' },
      ],
    },
    {
      title: 'System',
      items: [
        { path: '/settings', label: 'Einstellungen' },
        { path: '/audit', label: 'Protokoll' },
      ],
    },
  ];
}
