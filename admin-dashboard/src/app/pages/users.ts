import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { ApiService, UserQuery, errorMessage } from '../core/api.service';
import { PageResult, UserSummary } from '../core/models';
import { fmtDate, fmtNum, fmtRelative, userName } from '../shared/format';

@Component({
  selector: 'app-users',
  imports: [FormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Benutzer</h1>
    <p class="sub">Suchen, filtern, Premium vergeben, sperren oder exportieren.</p>
    <div class="card">
      <div class="row filters">
        <input type="search" placeholder="Name, E-Mail oder ID" [(ngModel)]="q" (keyup.enter)="search()" aria-label="Suche" />
        <select [(ngModel)]="plan" (change)="search()" aria-label="Plan">
          <option value="">Alle Pläne</option>
          <option value="PREMIUM">Premium</option>
          <option value="FREE">Kostenlos</option>
        </select>
        <select [(ngModel)]="status" (change)="search()" aria-label="Status">
          <option value="">Alle Status</option>
          <option value="active">Aktiv (nicht gesperrt)</option>
          <option value="inactive30">Seit 30 Tagen nicht gesehen</option>
          <option value="blocked">Gesperrt</option>
          <option value="admin">Admins</option>
        </select>
        <button (click)="search()">Suchen</button>
        <span class="spacer"></span>
        <button (click)="exportCsv()" [disabled]="exporting()">{{ exporting() ? 'Export …' : 'CSV exportieren' }}</button>
      </div>
      @if (error()) { <div class="error">{{ error() }}</div> }
      <div class="table-wrap">
        <table class="data">
          <thead>
            <tr>
              <th><button class="link" (click)="sortBy('id')">ID{{ arrow('id') }}</button></th>
              <th><button class="link" (click)="sortBy('firstname')">Name{{ arrow('firstname') }}</button></th>
              <th><button class="link" (click)="sortBy('email')">E-Mail{{ arrow('email') }}</button></th>
              <th>Plan</th>
              <th class="num">Routinen</th>
              <th class="num">Durchläufe</th>
              <th class="num">Geräte</th>
              <th><button class="link" (click)="sortBy('createdAt')">Registriert{{ arrow('createdAt') }}</button></th>
              <th><button class="link" (click)="sortBy('lastSeenAt')">Zuletzt aktiv{{ arrow('lastSeenAt') }}</button></th>
            </tr>
          </thead>
          <tbody>
            @for (u of result()?.items ?? []; track u.id) {
              <tr class="clickable" (click)="open(u)">
                <td class="muted">{{ u.id }}</td>
                <td>{{ name(u) }}</td>
                <td>{{ u.email }}</td>
                <td>
                  @if (u.role === 'ADMIN') { <span class="badge admin">Admin</span> }
                  @if (u.blocked) { <span class="badge blocked">Gesperrt</span> }
                  @else if (u.premiumActive) { <span class="badge premium">Premium</span> }
                  @else { <span class="badge">Free</span> }
                </td>
                <td class="num">{{ u.routines }}</td>
                <td class="num">{{ u.runs }}</td>
                <td class="num">{{ u.devices }}</td>
                <td>{{ date(u.createdAt) }}</td>
                <td>{{ rel(u.lastSeenAt) }}</td>
              </tr>
            } @empty {
              <tr><td colspan="9" class="muted">{{ loading() ? 'Lade …' : 'Keine Benutzer gefunden' }}</td></tr>
            }
          </tbody>
        </table>
      </div>
      @if (result(); as r) {
        <div class="row pager">
          <span class="muted">{{ n(r.total) }} Benutzer · Seite {{ r.page + 1 }} von {{ pages() }}</span>
          <span class="spacer"></span>
          <button (click)="go(r.page - 1)" [disabled]="r.page === 0">Zurück</button>
          <button (click)="go(r.page + 1)" [disabled]="r.page + 1 >= pages()">Weiter</button>
        </div>
      }
    </div>
  `,
  styles: `
    .filters { margin-bottom: 12px; }
    .filters input { min-width: 240px; }
    .table-wrap { overflow-x: auto; }
    .pager { margin-top: 12px; }
    th button.link { color: var(--text-2); font-weight: 600; font-size: 12px; }
  `,
})
export class UsersPage {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  q = '';
  plan = '';
  status = '';
  readonly sort = signal('createdAt');
  readonly dir = signal<'asc' | 'desc'>('desc');
  readonly page = signal(0);
  readonly result = signal<PageResult<UserSummary> | null>(null);
  readonly loading = signal(false);
  readonly exporting = signal(false);
  readonly error = signal('');

  name = userName;
  date = fmtDate;
  rel = fmtRelative;
  n = fmtNum;

  constructor() {
    this.load();
  }

  private query(): UserQuery {
    return { q: this.q, plan: this.plan, status: this.status, page: this.page(), size: 25, sort: this.sort(), dir: this.dir() };
  }

  pages(): number {
    const r = this.result();
    return r ? Math.max(1, Math.ceil(r.total / r.size)) : 1;
  }

  search(): void {
    this.page.set(0);
    this.load();
  }

  go(p: number): void {
    this.page.set(p);
    this.load();
  }

  sortBy(field: string): void {
    if (this.sort() === field) {
      this.dir.set(this.dir() === 'asc' ? 'desc' : 'asc');
    } else {
      this.sort.set(field);
      this.dir.set(field === 'createdAt' || field === 'lastSeenAt' ? 'desc' : 'asc');
    }
    this.load();
  }

  arrow(field: string): string {
    return this.sort() === field ? (this.dir() === 'asc' ? ' ↑' : ' ↓') : '';
  }

  load(): void {
    this.loading.set(true);
    this.error.set('');
    this.api.users(this.query()).subscribe({
      next: (r) => { this.result.set(r); this.loading.set(false); },
      error: (e) => { this.error.set(errorMessage(e)); this.loading.set(false); },
    });
  }

  open(u: UserSummary): void {
    this.router.navigate(['/users', u.id]);
  }

  exportCsv(): void {
    this.exporting.set(true);
    const { q, plan, status } = this.query();
    this.api.exportUsers({ q, plan, status }).subscribe({
      next: (blob) => {
        const url = URL.createObjectURL(blob);
        const a = document.createElement('a');
        a.href = url;
        a.download = `dorroo-benutzer-${new Date().toISOString().slice(0, 10)}.csv`;
        a.click();
        URL.revokeObjectURL(url);
        this.exporting.set(false);
      },
      error: (e) => { this.error.set(errorMessage(e)); this.exporting.set(false); },
    });
  }
}
