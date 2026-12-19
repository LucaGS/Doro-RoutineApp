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
    <div class="row">
      <div>
        <h1>Übersicht</h1>
        <p class="sub">Wie es Dorroo gerade geht.</p>
      </div>
      <span class="spacer"></span>
      <select [value]="days()" (change)="setDays(+$any($event.target).value)" aria-label="Zeitraum">
        <option value="14">14 Tage</option>
        <option value="30">30 Tage</option>
        <option value="90">90 Tage</option>
        <option value="180">180 Tage</option>
      </select>
      <button (click)="load()">Aktualisieren</button>
    </div>
    @if (error()) { <div class="error">{{ error() }}</div> }
    @if (o(); as o) {
      <div class="grid-tiles">
        <app-stat label="Benutzer gesamt" [value]="n(o.users)" [hint]="'+' + n(o.newUsers7d) + ' in 7 Tagen · +' + n(o.newUsers30d) + ' in 30'" />
        <app-stat label="Aktiv heute" [value]="n(o.active1d)" [hint]="'DAU / MAU ' + pct(o.active30d ? o.active1d / o.active30d : 0)" />
        <app-stat label="Aktiv 7 Tage" [value]="n(o.active7d)" hint="WAU" />
        <app-stat label="Aktiv 30 Tage" [value]="n(o.active30d)" hint="MAU" />
        <app-stat label="Premium" [value]="n(o.premiumUsers)" [hint]="pct(o.premiumShare, 1) + ' der Benutzer'" />
        <app-stat label="Geschätzter MRR" [value]="money(o.estimatedMrr, o.currency)" hint="Premium × Monatspreis" />
        <app-stat label="Durchläufe 30 Tage" [value]="n(o.runs30d)" [hint]="n(o.runsTotal) + ' insgesamt'" />
        <app-stat label="Schritte erledigt" [value]="pct(o.completionRate30d)" [hint]="'Ø ' + o.avgRunMinutes30d.toLocaleString('de-DE', { maximumFractionDigits: 1 }) + ' Min. je Durchlauf'" />
        <app-stat label="Routinen" [value]="n(o.routines)" [hint]="n(o.activities) + ' Schritte'" />
        <app-stat label="Push aktiviert" [value]="n(o.usersWithPush)" [hint]="pct(o.users ? o.usersWithPush / o.users : 0) + ' der Benutzer'" />
        <app-stat label="Belohnungen eingelöst" [value]="n(o.rewardsRedeemed30d)" hint="letzte 30 Tage" />
        <app-stat label="Gesperrt" [value]="n(o.blockedUsers)" [hint]="n(o.promoRedemptions30d) + ' Gutscheine in 30 Tagen'" />
      </div>
    }
    @if (series().length) {
      <div class="grid-2">
        <section class="card"><h2>Neue Benutzer pro Tag</h2><app-bar-chart [data]="signups()" ariaLabel="Neue Benutzer pro Tag" /></section>
        <section class="card"><h2>Aktive Benutzer pro Tag</h2><app-bar-chart [data]="active()" ariaLabel="Aktive Benutzer pro Tag" /></section>
        <section class="card"><h2>Abgeschlossene Routinen pro Tag</h2><app-bar-chart [data]="runs()" ariaLabel="Durchläufe pro Tag" /></section>
        <section class="card"><h2>Eingelöste Belohnungen pro Tag</h2><app-bar-chart [data]="redemptions()" ariaLabel="Belohnungen pro Tag" /></section>
      </div>
    }
  `,
})
export class OverviewPage {
  private readonly api = inject(ApiService);
  readonly o = signal<Overview | null>(null);
  readonly series = signal<DayPoint[]>([]);
  readonly days = signal(30);
  readonly error = signal('');

  readonly signups = computed(() => this.toBars((d) => d.signups));
  readonly active = computed(() => this.toBars((d) => d.activeUsers));
  readonly runs = computed(() => this.toBars((d) => d.runs));
  readonly redemptions = computed(() => this.toBars((d) => d.redemptions));

  n = fmtNum;
  pct = fmtPct;
  money = fmtMoney;

  constructor() {
    this.load();
  }

  setDays(d: number): void {
    this.days.set(d);
    this.loadSeries();
  }

  load(): void {
    this.error.set('');
    this.api.overview().subscribe({ next: (o) => this.o.set(o), error: (e) => this.error.set(errorMessage(e)) });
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
