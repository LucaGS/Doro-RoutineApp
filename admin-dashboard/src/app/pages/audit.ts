import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { AuditEntry } from '../core/models';
import { fmtDateTime } from '../shared/format';

const LABELS: Record<string, string> = {
  'user.plan': 'Plan geändert', 'user.block': 'Gesperrt', 'user.unblock': 'Entsperrt', 'user.logout': 'Abgemeldet',
  'user.admin.grant': 'Admin-Rolle vergeben', 'user.admin.revoke': 'Admin-Rolle entzogen', 'user.push': 'Push gesendet', 'user.delete': 'Konto gelöscht', 'settings.update': 'Einstellungen geändert',
  'promo.create': 'Code angelegt', 'promo.update': 'Code geändert', 'promo.delete': 'Code gelöscht', 'campaign.send': 'Kampagne gesendet',
};

@Component({
  selector: 'app-audit',
  imports: [RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Protokoll</h1>
    <p class="sub">Alle Änderungen aus dem Dashboard.</p>
    @if (error()) { <div class="error">{{ error() }}</div> }
    <section class="card">
      <table class="data">
        <thead><tr><th>Zeit</th><th>Admin</th><th>Aktion</th><th>Benutzer</th><th>Details</th></tr></thead>
        <tbody>
          @for (e of entries(); track e.id) {
            <tr>
              <td>{{ dt(e.createdAt) }}</td>
              <td class="muted">{{ e.actor ?? '–' }}</td>
              <td>{{ label(e.action) }}</td>
              <td>@if (e.targetUserId) { <a [routerLink]="['/users', e.targetUserId]">#{{ e.targetUserId }}</a> }</td>
              <td class="muted">{{ e.details }}</td>
            </tr>
          } @empty { <tr><td colspan="5" class="muted">Noch keine Einträge</td></tr> }
        </tbody>
      </table>
      <div class="row pager">
        <button (click)="go(page() - 1)" [disabled]="page() === 0">Neuer</button>
        <button (click)="go(page() + 1)" [disabled]="entries().length < 100">Älter</button>
      </div>
    </section>
  `,
  styles: `.pager { margin-top: 12px; }`,
})
export class AuditPage {
  private readonly api = inject(ApiService);
  readonly entries = signal<AuditEntry[]>([]);
  readonly page = signal(0);
  readonly error = signal('');
  dt = fmtDateTime;

  constructor() {
    this.go(0);
  }

  label(a: string): string {
    return LABELS[a] ?? a;
  }

  go(p: number): void {
    this.page.set(p);
    this.api.audit(p).subscribe({ next: (e) => this.entries.set(e), error: (e) => this.error.set(errorMessage(e)) });
  }
}
