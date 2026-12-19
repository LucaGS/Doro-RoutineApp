import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { RouterLink } from '@angular/router';
import { forkJoin } from 'rxjs';
import { ApiService, errorMessage } from '../core/api.service';
import { Overview, SettingView, UserSummary } from '../core/models';
import { StatTile } from '../shared/stat-tile';
import { fmtDate, fmtMoney, fmtNum, fmtPct, userName } from '../shared/format';

@Component({
  selector: 'app-monetization',
  imports: [FormsModule, RouterLink, StatTile],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Monetarisierung</h1>
    <p class="sub">Premium-Benutzer, Preise und was ein Abo-Modell einbringen könnte.</p>
    @if (error()) { <div class="error">{{ error() }}</div> }
    @if (o(); as o) {
      <div class="grid-tiles">
        <app-stat label="Premium aktiv" [value]="n(o.premiumUsers)" [hint]="pct(o.premiumShare, 1) + ' Conversion'" />
        <app-stat label="Geschätzter MRR" [value]="money(o.estimatedMrr)" [hint]="'ARR ' + money(o.estimatedMrr * 12)" />
        <app-stat label="Paywall" [value]="setting('paywall.enabled') === 'true' ? 'Aktiv' : 'Aus'" hint="unter Einstellungen" />
        <app-stat label="Läuft in 14 Tagen ab" [value]="n(expiringSoon())" hint="Premium-Benutzer" />
      </div>
    }

    <div class="grid-2">
      <section class="card stack">
        <h2>Preise</h2>
        <table class="data">
          <tbody>
            <tr><td>Monatlich</td><td class="num">{{ money(num('price.monthly')) }}</td></tr>
            <tr><td>Jährlich</td><td class="num">{{ money(num('price.yearly')) }} <span class="muted small">({{ money(num('price.yearly') / 12) }}/Monat, {{ yearlyDiscount() }} günstiger)</span></td></tr>
            <tr><td>Lifetime</td><td class="num">{{ money(num('price.lifetime')) }}</td></tr>
            <tr><td>Testphase</td><td class="num">{{ setting('trial.days') }} Tage</td></tr>
          </tbody>
        </table>
        <div class="small muted">Free-Limits: {{ setting('free.maxRoutines') }} Routinen, {{ setting('free.maxActivitiesPerRoutine') }} Schritte je Routine, {{ setting('free.maxRewards') }} Belohnungen.</div>
        <a routerLink="/settings" class="small">Preise und Limits ändern →</a>
      </section>

      <section class="card stack">
        <h2>Umsatz-Rechner</h2>
        <div class="row calc">
          <label class="field">Basis
            <select [(ngModel)]="base">
              <option value="mau">Aktive Benutzer (30 Tage)</option>
              <option value="users">Alle Benutzer</option>
              <option value="custom">Eigene Zahl</option>
            </select>
          </label>
          @if (base === 'custom') {
            <label class="field">Benutzer <input type="number" min="0" [(ngModel)]="customUsers" /></label>
          }
          <label class="field">Conversion % <input type="number" min="0" max="100" step="0.5" [(ngModel)]="conversion" /></label>
          <label class="field">davon Jahresabo % <input type="number" min="0" max="100" step="5" [(ngModel)]="yearlyShare" /></label>
          <label class="field">Store-Gebühr % <input type="number" min="0" max="50" step="1" [(ngModel)]="storeFee" /></label>
        </div>
        @let p = projection();
        <table class="data">
          <tbody>
            <tr><td>Zahlende Benutzer</td><td class="num">{{ n(p.payers) }}</td></tr>
            <tr><td>Umsatz pro Monat (brutto)</td><td class="num">{{ money(p.mrr) }}</td></tr>
            <tr><td>Nach Store-Gebühr</td><td class="num"><strong>{{ money(p.net) }}</strong></td></tr>
            <tr><td>Pro Jahr nach Gebühr</td><td class="num">{{ money(p.net * 12) }}</td></tr>
          </tbody>
        </table>
        <div class="small muted">Typisch für Abo-Apps: 2–5 % Conversion; Google Play und Apple nehmen bei Abos meist 15 %.</div>
      </section>
    </div>

    <section class="card">
      <div class="row"><h2>Premium-Benutzer</h2><span class="spacer"></span><a routerLink="/promo-codes" class="small">Gutscheincodes →</a></div>
      <table class="data">
        <thead><tr><th>Name</th><th>E-Mail</th><th>Premium bis</th><th class="num">Durchläufe</th></tr></thead>
        <tbody>
          @for (u of premium(); track u.id) {
            <tr class="clickable" [routerLink]="['/users', u.id]">
              <td>{{ name(u) }}</td><td>{{ u.email }}</td>
              <td>{{ u.premiumUntil ? date(u.premiumUntil) : 'unbegrenzt' }}</td>
              <td class="num">{{ u.runs }}</td>
            </tr>
          } @empty { <tr><td colspan="4" class="muted">Noch keine Premium-Benutzer. Vergib Premium bei einem Benutzer oder per Gutscheincode.</td></tr> }
        </tbody>
      </table>
    </section>
  `,
  styles: `
    .calc label { flex: 1; min-width: 120px; }
    .calc input, .calc select { width: 100%; }
  `,
})
export class MonetizationPage {
  private readonly api = inject(ApiService);
  readonly o = signal<Overview | null>(null);
  readonly settings = signal<SettingView[]>([]);
  readonly premium = signal<UserSummary[]>([]);
  readonly error = signal('');

  base = 'mau';
  customUsers = 1000;
  conversion = 3;
  yearlyShare = 40;
  storeFee = 15;

  n = fmtNum;
  pct = fmtPct;
  date = fmtDate;
  name = userName;

  readonly expiringSoon = computed(() => {
    const limit = Date.now() + 14 * 86400000;
    return this.premium().filter((u) => u.premiumUntil && new Date(u.premiumUntil).getTime() < limit).length;
  });

  constructor() {
    forkJoin({
      o: this.api.overview(),
      s: this.api.settings(),
      p: this.api.users({ plan: 'PREMIUM', size: 200, sort: 'premiumUntil', dir: 'asc' }),
    }).subscribe({
      next: ({ o, s, p }) => { this.o.set(o); this.settings.set(s); this.premium.set(p.items); },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  setting(key: string): string {
    return this.settings().find((s) => s.key === key)?.value ?? '';
  }

  num(key: string): number {
    return parseFloat(this.setting(key)) || 0;
  }

  money(v: number): string {
    return fmtMoney(v, this.setting('currency') || 'EUR');
  }

  yearlyDiscount(): string {
    const m = this.num('price.monthly') * 12;
    return m ? fmtPct(1 - this.num('price.yearly') / m) : '–';
  }

  // Wird bei jeder Änderungserkennung neu berechnet, da die Eingaben einfache Felder sind
  projection(): { payers: number; mrr: number; net: number } {
    const o = this.o();
    const base = this.base === 'custom' ? this.customUsers : this.base === 'users' ? (o?.users ?? 0) : (o?.active30d ?? 0);
    const payers = Math.round(base * (this.conversion || 0) / 100);
    const yearly = Math.min(100, Math.max(0, this.yearlyShare || 0)) / 100;
    const perPayer = (1 - yearly) * this.num('price.monthly') + yearly * (this.num('price.yearly') / 12);
    const mrr = payers * perPayer;
    return { payers, mrr, net: mrr * (1 - (this.storeFee || 0) / 100) };
  }
}
