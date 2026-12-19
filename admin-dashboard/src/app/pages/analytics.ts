import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { ApiService, errorMessage } from '../core/api.service';
import { Cohort, Usage } from '../core/models';
import { BarChart, BarDatum } from '../shared/bar-chart';
import { fmtPct } from '../shared/format';

const WEEKDAYS = ['Mo', 'Di', 'Mi', 'Do', 'Fr', 'Sa', 'So'];

@Component({
  selector: 'app-analytics',
  imports: [BarChart],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Nutzung & Retention</h1>
    <p class="sub">Welche Funktionen genutzt werden und wer wiederkommt. Gute Kandidaten für Premium sind Funktionen, die treue Benutzer stark nutzen.</p>
    @if (error()) { <div class="error">{{ error() }}</div> }

    <section class="card">
      <div class="row"><h2>Wöchentliche Retention</h2><span class="spacer"></span><span class="small muted">Anteil einer Registrierungswoche mit mind. einem Durchlauf in Woche n</span></div>
      <div class="table-wrap">
        <table class="data cohort">
          <thead>
            <tr><th>Woche ab</th><th class="num">Neu</th>
              @for (w of weekCols(); track w) { <th class="num">W{{ w }}</th> }
            </tr>
          </thead>
          <tbody>
            @for (c of cohorts(); track c.weekStart) {
              <tr>
                <td>{{ week(c.weekStart) }}</td>
                <td class="num">{{ c.size }}</td>
                @for (w of weekCols(); track w) {
                  @if (w < c.retention.length) {
                    <td class="num cell" [style.background]="heat(c.size ? c.retention[w] : -1)" [style.color]="c.retention[w] > 0.55 ? '#fff' : ''">
                      {{ c.size ? pct(c.retention[w]) : '–' }}
                    </td>
                  } @else { <td></td> }
                }
              </tr>
            }
          </tbody>
        </table>
      </div>
    </section>

    @if (usage(); as u) {
      <div class="grid-2">
        <section class="card"><h2>Durchläufe nach Uhrzeit (90 Tage)</h2><app-bar-chart [data]="byHour()" [maxLabels]="8" ariaLabel="Durchläufe nach Uhrzeit" /></section>
        <section class="card"><h2>Durchläufe nach Wochentag (90 Tage)</h2><app-bar-chart [data]="byWeekday()" ariaLabel="Durchläufe nach Wochentag" /></section>
      </div>
      <div class="grid-2">
        <section class="card">
          <h2>Funktionen: Anteil der Benutzer</h2>
          @for (f of adoption(); track f.label) {
            <div class="meter">
              <div class="meter-label"><span>{{ f.label }}</span><span class="muted">{{ pct(f.value, 1) }}</span></div>
              <div class="track"><div class="fill" [style.width.%]="f.value * 100"></div></div>
            </div>
          }
        </section>
        <section class="card">
          <h2>Routinen pro Benutzer</h2>
          <app-bar-chart [data]="perUser()" ariaLabel="Routinen pro Benutzer" />
          <p class="small muted">Ø {{ u.avgStepsPerRoutine.toLocaleString('de-DE', { maximumFractionDigits: 1 }) }} Schritte je Routine · Ø {{ u.avgStepMinutes.toLocaleString('de-DE', { maximumFractionDigits: 1 }) }} Min. je Schritt.
            Hilft beim Festlegen der Free-Limits.</p>
        </section>
      </div>
      <section class="card">
        <h2>Häufige Routinen-Namen</h2>
        <p class="small muted">Ideen für Vorlagen (z. B. als Premium-Vorlagenpaket). Nur Namen, die mindestens zweimal vorkommen.</p>
        <div class="row">
          @for (r of u.popularRoutineNames; track r.name) {
            <span class="badge">{{ r.name }} · {{ r.count }}</span>
          } @empty { <span class="muted">Noch zu wenig Daten</span> }
        </div>
      </section>
    }
  `,
  styles: `
    section.card { margin-bottom: 20px; }
    .grid-2 > section.card { margin-bottom: 0; }
    .table-wrap { overflow-x: auto; }
    .cohort td.cell { min-width: 56px; }
    .meter { margin-bottom: 10px; }
    .meter-label { display: flex; justify-content: space-between; font-size: 13px; margin-bottom: 4px; }
    .track { height: 8px; background: var(--grid); border-radius: 4px; overflow: hidden; }
    .fill { height: 100%; background: var(--series-1); border-radius: 4px; }
  `,
})
export class AnalyticsPage {
  private readonly api = inject(ApiService);
  readonly cohorts = signal<Cohort[]>([]);
  readonly usage = signal<Usage | null>(null);
  readonly error = signal('');

  readonly weekCols = computed(() => {
    const max = Math.max(0, ...this.cohorts().map((c) => c.retention.length));
    return Array.from({ length: max }, (_, i) => i);
  });
  readonly byHour = computed<BarDatum[]>(() => (this.usage()?.runsByHour ?? []).map((v, h) => ({ label: `${h} Uhr`, value: v })));
  readonly byWeekday = computed<BarDatum[]>(() => (this.usage()?.runsByWeekday ?? []).map((v, i) => ({ label: WEEKDAYS[i], value: v })));
  readonly perUser = computed<BarDatum[]>(() => Object.entries(this.usage()?.routinesPerUser ?? {}).map(([k, v]) => ({ label: k, value: v })));
  readonly adoption = computed(() => Object.entries(this.usage()?.featureAdoption ?? {}).map(([label, value]) => ({ label, value })));

  pct = fmtPct;

  constructor() {
    this.api.retention(10).subscribe({ next: (c) => this.cohorts.set(c), error: (e) => this.error.set(errorMessage(e)) });
    this.api.usage().subscribe({ next: (u) => this.usage.set(u), error: (e) => this.error.set(errorMessage(e)) });
  }

  week(d: string): string {
    return new Date(d + 'T12:00:00').toLocaleDateString('de-DE', { day: '2-digit', month: '2-digit', year: '2-digit' });
  }

  /** Sequentielle Skala im Petrol der App, hell (wenig) bis dunkel (viel). */
  heat(v: number): string {
    if (v < 0) return 'transparent';
    const steps = ['#eef6f3', '#d2ebe4', '#a8d6ca', '#72bba9', '#3a9c88', '#0e7a6d', '#0f3d37'];
    return steps[Math.min(steps.length - 1, Math.floor(v * steps.length))];
  }
}
