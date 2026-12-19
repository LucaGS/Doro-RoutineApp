import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { ApiService, errorMessage } from '../core/api.service';
import { PromoCode, RedemptionView } from '../core/models';
import { fmtDate, fmtDateTime } from '../shared/format';

@Component({
  selector: 'app-promo-codes',
  imports: [FormsModule, RouterLink],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Gutscheincodes</h1>
    <p class="sub">Codes schalten Premium für eine Anzahl Tage frei. Die App löst sie über <code>POST /api/v1/promo/redeem</code> ein.</p>
    @if (error()) { <div class="error">{{ error() }}</div> }
    @if (notice()) { <div class="notice">{{ notice() }}</div> }

    <section class="card stack">
      <h2>Neuer Code</h2>
      <div class="row form">
        <label class="field">Code (leer = zufällig) <input [(ngModel)]="code" placeholder="z. B. LAUNCH2027" maxlength="40" /></label>
        <label class="field">Premium-Tage <input type="number" min="1" max="3650" [(ngModel)]="days" /></label>
        <label class="field">Max. Einlösungen <input type="number" min="1" [(ngModel)]="max" placeholder="unbegrenzt" /></label>
        <label class="field">Gültig bis <input type="date" [(ngModel)]="validUntil" /></label>
        <label class="field grow">Notiz <input [(ngModel)]="note" placeholder="z. B. Instagram-Aktion" /></label>
        <button class="primary" (click)="create()">Anlegen</button>
      </div>
    </section>

    <section class="card">
      <table class="data">
        <thead><tr><th>Code</th><th class="num">Tage</th><th class="num">Eingelöst</th><th>Gültig bis</th><th>Notiz</th><th>Status</th><th></th></tr></thead>
        <tbody>
          @for (c of codes(); track c.id) {
            <tr>
              <td><code>{{ c.code }}</code> <button class="link small" (click)="copy(c.code)">kopieren</button></td>
              <td class="num">{{ c.premiumDays }}</td>
              <td class="num"><button class="link" (click)="showRedemptions(c)">{{ c.redemptions }}{{ c.maxRedemptions ? ' / ' + c.maxRedemptions : '' }}</button></td>
              <td>{{ c.validUntil ? date(c.validUntil) : '–' }}</td>
              <td class="muted">{{ c.note }}</td>
              <td>
                @if (!c.active) { <span class="badge">Pausiert</span> }
                @else if (expired(c)) { <span class="badge blocked">Abgelaufen</span> }
                @else { <span class="badge ok">Aktiv</span> }
              </td>
              <td class="actions">
                <button (click)="toggle(c)">{{ c.active ? 'Pausieren' : 'Aktivieren' }}</button>
                <button class="danger" [class.solid]="confirmId() === c.id" (click)="remove(c)">{{ confirmId() === c.id ? 'Wirklich löschen?' : 'Löschen' }}</button>
              </td>
            </tr>
            @if (openId() === c.id) {
              <tr><td colspan="7">
                @for (r of redemptions(); track r.userId) {
                  <div class="small"><a [routerLink]="['/users', r.userId]">{{ r.email }}</a> · {{ dateTime(r.redeemedAt) }}</div>
                } @empty { <div class="small muted">Noch nicht eingelöst</div> }
              </td></tr>
            }
          } @empty { <tr><td colspan="7" class="muted">Noch keine Codes</td></tr> }
        </tbody>
      </table>
    </section>
  `,
  styles: `
    section.card { margin-bottom: 16px; }
    .form { align-items: flex-end; }
    .form .grow { flex: 1; min-width: 160px; }
    .form input[type=number] { width: 120px; }
    .actions { white-space: nowrap; text-align: right; }
    code { font-family: ui-monospace, monospace; font-weight: 600; }
  `,
})
export class PromoCodesPage {
  private readonly api = inject(ApiService);
  readonly codes = signal<PromoCode[]>([]);
  readonly redemptions = signal<RedemptionView[]>([]);
  readonly openId = signal<number | null>(null);
  readonly confirmId = signal<number | null>(null);
  readonly error = signal('');
  readonly notice = signal('');
  code = '';
  days = 30;
  max: number | null = null;
  validUntil = '';
  note = '';

  date = fmtDate;
  dateTime = fmtDateTime;

  constructor() {
    this.load();
  }

  load(): void {
    this.api.promoCodes().subscribe({ next: (c) => this.codes.set(c), error: (e) => this.error.set(errorMessage(e)) });
  }

  expired(c: PromoCode): boolean {
    return (!!c.validUntil && new Date(c.validUntil).getTime() < Date.now())
      || (c.maxRedemptions !== null && c.redemptions >= c.maxRedemptions);
  }

  private until(): string | null {
    return this.validUntil ? new Date(this.validUntil + 'T23:59:59').toISOString() : null;
  }

  create(): void {
    this.error.set('');
    this.api.createPromo({ code: this.code, premiumDays: this.days, maxRedemptions: this.max || null, validUntil: this.until(), note: this.note })
      .subscribe({
        next: (c) => {
          this.notice.set(`Code ${c.code} angelegt`);
          this.code = ''; this.note = ''; this.max = null; this.validUntil = '';
          this.load();
        },
        error: (e) => this.error.set(errorMessage(e)),
      });
  }

  toggle(c: PromoCode): void {
    this.api.updatePromo(c.id, { premiumDays: c.premiumDays, maxRedemptions: c.maxRedemptions, validUntil: c.validUntil, note: c.note ?? '', active: !c.active })
      .subscribe({ next: () => this.load(), error: (e) => this.error.set(errorMessage(e)) });
  }

  remove(c: PromoCode): void {
    if (this.confirmId() !== c.id) { this.confirmId.set(c.id); return; }
    this.confirmId.set(null);
    this.api.deletePromo(c.id).subscribe({ next: () => { this.notice.set(`Code ${c.code} gelöscht`); this.load(); }, error: (e) => this.error.set(errorMessage(e)) });
  }

  showRedemptions(c: PromoCode): void {
    if (this.openId() === c.id) { this.openId.set(null); return; }
    this.openId.set(c.id);
    this.redemptions.set([]);
    this.api.promoRedemptions(c.id).subscribe({ next: (r) => this.redemptions.set(r) });
  }

  copy(code: string): void {
    navigator.clipboard?.writeText(code).then(() => this.notice.set(`${code} kopiert`));
  }
}
