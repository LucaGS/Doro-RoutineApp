import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { ApiService, errorMessage } from '../core/api.service';
import { DayPoint, Overview } from '../core/models';
import { BarChart, BarDatum } from '../shared/bar-chart';
import { StatTile } from '../shared/stat-tile';
import { fmtMoney, fmtNum, fmtPct } from '../shared/format';

@Component({
  selector: 'app-overview',
  imports: [StatTile, BarChart],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <header class="row head">
      <div>
        <h1>Übersicht</h1>
        <p class="sub">Wie es Dorroo gerade geht{{ loadedAt() ? ', Stand ' + loadedAt() : '' }}.</p>
      </div>
      <span class="spacer"></span>
      <div class="segmented" role="group" aria-label="Zeitraum der Diagramme">
        @for (d of ranges; track d) {
          <button type="button" [attr.aria-pressed]="days() === d" (click)="setDays(d)">{{ d }} Tage</button>
        }
      </div>
      <button (click)="load()">Aktualisieren</button>
    </header>
    @if (error()) { <div class="error">{{ error() }}</div> }
    @if (o(); as o) {
      <div class="grid-tiles lead">
        <app-stat label="Benutzer" [value]="n(o.users)" [hint]="'+' + n(o.newUsers7d) + ' in 7 Tagen, +' + n(o.newUsers30d) + ' in 30'" />
        <app-stat label="Heute aktiv" [value]="n(o.active1d)" [hint]="pct(o.active30d ? o.active1d / o.active30d : 0) + ' der Monatsaktiven'" />
        <app-stat label="Durchläufe in 30 Tagen" [value]="n(o.runs30d)" [hint]="n(o.runsTotal) + ' insgesamt'" />
        <app-stat label="Premium" [value]="n(o.premiumUsers)" [hint]="pct(o.premiumShare, 1) + ' der Benutzer'" />
        <app-stat label="Geschätzter Monatsumsatz" tone="money" [value]="money(o.estimatedMrr, o.currency)" hint="Premium mal Monatspreis" />
      </div>
    }
    <div class="main-row">
      <section class="card hero-chart">
        <h2>Aktive Benutzer pro Tag</h2>
        @if (series().length) {
          <app-bar-chart [data]="active()" [height]="330" [maxLabels]="6" ariaLabel="Aktive Benutzer pro Tag" />
        } @else {
          <p class="muted">Noch keine Daten für diesen Zeitraum.</p>
        }
      </section>
      @if (o(); as o) {
        <section class="card ledger">
          <h2>Weitere Zahlen</h2>
          <dl>
            <div><dt>Aktiv in 7 Tagen</dt><dd>{{ n(o.active7d) }}</dd></div>
            <div><dt>Aktiv in 30 Tagen</dt><dd>{{ n(o.active30d) }}</dd></div>
            <div><dt>Schritte erledigt<small>Ø {{ minutes(o.avgRunMinutes30d) }} Min. je Durchlauf</small></dt><dd>{{ pct(o.completionRate30d) }}</dd></div>
            <div><dt>Routinen<small>{{ n(o.activities) }} Schritte</small></dt><dd>{{ n(o.routines) }}</dd></div>
            <div><dt>Push aktiviert<small>{{ pct(o.users ? o.usersWithPush / o.users : 0) }} der Benutzer</small></dt><dd>{{ n(o.usersWithPush) }}</dd></div>
            <div><dt>Belohnungen eingelöst<small>letzte 30 Tage</small></dt><dd>{{ n(o.rewardsRedeemed30d) }}</dd></div>
            <div><dt>Gutscheine eingelöst<small>letzte 30 Tage</small></dt><dd>{{ n(o.promoRedemptions30d) }}</dd></div>
            <div><dt>Gesperrt</dt><dd [class.alert]="o.blockedUsers > 0">{{ n(o.blockedUsers) }}</dd></div>
          </dl>
        </section>
      }
    </div>
    @if (series().length) {
      <div class="grid-3">
        <section class="card"><h2>Neue Benutzer pro Tag</h2><app-bar-chart [data]="signups()" [height]="140" [maxLabels]="5" ariaLabel="Neue Benutzer pro Tag" /></section>
        <section class="card"><h2>Abgeschlossene Routinen pro Tag</h2><app-bar-chart [data]="runs()" [height]="140" [maxLabels]="5" ariaLabel="Durchläufe pro Tag" /></section>
        <section class="card"><h2>Eingelöste Belohnungen pro Tag</h2><app-bar-chart [data]="redemptions()" [height]="140" [maxLabels]="5" color="var(--series-2)" ariaLabel="Belohnungen pro Tag" /></section>
      </div>
    }
  `,
  styles: `
    .head { align-items: flex-end; margin-bottom: 4px; }
    .head .sub { margin-bottom: 20px; }
    .head .segmented, .head > button { margin-bottom: 20px; }
    .lead { grid-template-columns: repeat(auto-fit, minmax(190px, 1fr)); }
    .main-row { display: grid; grid-template-columns: minmax(0, 1fr) 320px; gap: 20px; margin-bottom: 20px; }
    .grid-3 { display: grid; grid-template-columns: repeat(auto-fit, minmax(min(300px, 100%), 1fr)); gap: 20px; }
    dl { margin: 0; }
    dl div { display: flex; justify-content: space-between; align-items: baseline; gap: 12px; padding: 9px 0; border-bottom: 1px solid var(--grid); }
    dl div:first-child { padding-top: 0; }
    dl div:last-child { border-bottom: none; padding-bottom: 0; }
    dt { display: flex; flex-direction: column; }
    dt small { font-size: 13px; color: var(--text-2); }
    dd { margin: 0; font-family: var(--font-display); font-size: 20px; font-weight: 650; font-variant-numeric: tabular-nums; }
    dd.alert { color: var(--danger); }
    @media (max-width: 1080px) { .main-row { grid-template-columns: minmax(0, 1fr); } }
    @media (max-width: 560px) { .lead { grid-template-columns: repeat(2, minmax(0, 1fr)); } .lead app-stat:last-child { grid-column: 1 / -1; } }
  `,
})
export class OverviewPage {
  private readonly api = inject(ApiService);
  readonly o = signal<Overview | null>(null);
  readonly series = signal<DayPoint[]>([]);
  readonly days = signal(30);
  readonly error = signal('');
  readonly loadedAt = signal('');
  readonly ranges = [14, 30, 90, 180];

  readonly signups = computed(() => this.toBars((d) => d.signups));
  readonly active = computed(() => this.toBars((d) => d.activeUsers));
  readonly runs = computed(() => this.toBars((d) => d.runs));
  readonly redemptions = computed(() => this.toBars((d) => d.redemptions));

  n = fmtNum;
  pct = fmtPct;
  money = fmtMoney;
  minutes = (v: number) => v.toLocaleString('de-DE', { maximumFractionDigits: 1 });

  constructor() {
    this.load();
  }

  setDays(d: number): void {
    this.days.set(d);
    this.loadSeries();
  }

  load(): void {
    this.error.set('');
    this.api.overview().subscribe({ next: (o) => { this.o.set(o); this.loadedAt.set(new Date().toLocaleTimeString('de-DE', { hour: '2-digit', minute: '2-digit' }) + ' Uhr'); }, error: (e) => this.error.set(errorMessage(e)) });
    this.loadSeries();
  }

  private loadSeries(): void {
    this.api.timeseries(this.days()).subscribe({ next: (s) => this.series.set(s), error: (e) => this.error.set(errorMessage(e)) });
  }

  private toBars(pick: (d: DayPoint) => number): BarDatum[] {
    return this.series().map((d) => ({
      label: new Date(d.date + 'T12:00:00').toLocaleDateString('de-DE', { day: '2-digit', month: '2-digit' }),
      value: pick(d),
    }));
  }
}
