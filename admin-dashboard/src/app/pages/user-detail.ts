import { ChangeDetectionStrategy, Component, inject, input, signal, effect } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router, RouterLink } from '@angular/router';
import { Observable } from 'rxjs';
import { ApiService, errorMessage } from '../core/api.service';
import { UserDetail } from '../core/models';
import { StatTile } from '../shared/stat-tile';
import { fmtDate, fmtDateTime, fmtNum, fmtRelative, fmtSeconds, userName } from '../shared/format';

const WEEKDAYS = ['Mo', 'Di', 'Mi', 'Do', 'Fr', 'Sa', 'So'];

@Component({
  selector: 'app-user-detail',
  imports: [FormsModule, RouterLink, StatTile],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <a routerLink="/users" class="small">← Alle Benutzer</a>
    @if (error()) { <div class="error">{{ error() }}</div> }
    @if (notice()) { <div class="notice">{{ notice() }}</div> }
    @if (d(); as d) {
      <div class="row head">
        <div>
          <h1>{{ name(d.user) }}</h1>
          <p class="sub">{{ d.user.email }} · ID {{ d.user.id }} · registriert {{ date(d.user.createdAt) }} · zuletzt aktiv {{ rel(d.user.lastSeenAt) }}</p>
        </div>
        <span class="spacer"></span>
        @if (d.user.role === 'ADMIN') { <span class="badge admin">Admin</span> }
        @if (d.user.blocked) { <span class="badge blocked">Gesperrt</span> }
        @if (d.user.premiumActive) { <span class="badge premium">Premium{{ d.user.premiumUntil ? ' bis ' + date(d.user.premiumUntil) : ' unbegrenzt' }}</span> }
        @else { <span class="badge">Free</span> }
      </div>

      <div class="grid-tiles">
        <app-stat label="Routinen" [value]="n(d.user.routines)" />
        <app-stat label="Durchläufe" [value]="n(d.user.runs)" [hint]="'letzter ' + rel(d.user.lastRunAt)" />
        <app-stat label="Sterne" [value]="n(d.starsEarned - d.starsSpent)" [hint]="n(d.starsEarned) + ' verdient · ' + n(d.starsSpent) + ' ausgegeben'" />
        <app-stat label="Geräte mit Push" [value]="n(d.user.devices)" />
      </div>

      <div class="grid-2">
        <section class="card stack">
          <h2>Premium</h2>
          <div class="row">
            <button (click)="addDays(7)">+7 Tage</button>
            <button (click)="addDays(30)">+30 Tage</button>
            <button (click)="addDays(365)">+1 Jahr</button>
            <button (click)="unlimited()">Unbegrenzt</button>
            <button class="danger" (click)="toFree()" [disabled]="!d.user.premiumActive && d.user.plan === 'FREE'">Auf Free setzen</button>
          </div>
          <div class="row">
            <label class="field">Premium bis Datum
              <input type="date" [(ngModel)]="untilDate" />
            </label>
            <button (click)="setUntil()" [disabled]="!untilDate">Setzen</button>
          </div>
          @if (d.promoCodes.length) { <div class="small muted">Eingelöste Gutscheine: {{ d.promoCodes.join(', ') }}</div> }
        </section>

        <section class="card stack">
          <h2>Push-Nachricht senden</h2>
          <label class="field">Titel <input [(ngModel)]="pushTitle" maxlength="100" /></label>
          <label class="field">Text <textarea rows="2" [(ngModel)]="pushBody" maxlength="500"></textarea></label>
          <div class="row">
            <button class="primary" (click)="sendPush()" [disabled]="!pushTitle || !pushBody || d.user.devices === 0">Senden</button>
            @if (d.user.devices === 0) { <span class="small muted">Keine Geräte mit Push</span> }
          </div>
        </section>
      </div>

      <section class="card">
        <h2>Routinen</h2>
        <table class="data">
          <thead><tr><th>Name</th><th>Plan</th><th class="num">Schritte</th><th class="num">Minuten</th><th>Erinnerung</th></tr></thead>
          <tbody>
            @for (r of d.routines; track r.id) {
              <tr>
                <td><span class="dot" [style.background]="r.color || '#ccc'"></span>{{ r.icon }} {{ r.name }}</td>
                <td>{{ schedule(r.scheduleDays, r.scheduleTime) }}</td>
                <td class="num">{{ r.steps }}</td>
                <td class="num">{{ r.minutes }}</td>
                <td>{{ r.reminderEnabled ? 'an' : 'aus' }}</td>
              </tr>
            } @empty { <tr><td colspan="5" class="muted">Keine Routinen</td></tr> }
          </tbody>
        </table>
      </section>

      <section class="card">
        <h2>Letzte Durchläufe</h2>
        <table class="data">
          <thead><tr><th>Routine</th><th>Beendet</th><th class="num">Geplant</th><th class="num">Gebraucht</th><th class="num">Schritte</th></tr></thead>
          <tbody>
            @for (r of d.recentRuns; track r.id) {
              <tr>
                <td>{{ r.routineIcon }} {{ r.routineName }}</td>
                <td>{{ dateTime(r.finishedAt) }}</td>
                <td class="num">{{ secs(r.plannedSeconds) }}</td>
                <td class="num">{{ secs(r.actualSeconds) }}</td>
                <td class="num">{{ r.stepsDone ?? 0 }}/{{ r.stepsTotal ?? 0 }}{{ r.stepsSkipped ? ' (' + r.stepsSkipped + ' übersprungen)' : '' }}</td>
              </tr>
            } @empty { <tr><td colspan="5" class="muted">Noch keine Durchläufe</td></tr> }
          </tbody>
        </table>
      </section>

      <section class="card stack danger-zone">
        <h2>Konto</h2>
        <div class="row">
          <button (click)="logoutEverywhere()">Auf allen Geräten abmelden</button>
          @if (d.user.role === 'ADMIN') {
            <button class="danger" (click)="setRole('USER')">Admin-Rolle entziehen</button>
          } @else {
            <button (click)="setRole('ADMIN')">Zum Admin machen</button>
          }
          @if (d.user.blocked) {
            <button (click)="block(false)">Entsperren</button>
          } @else {
            <button class="danger" (click)="block(true)">Sperren</button>
          }
        </div>
        <div class="row">
          <label class="field">Zum Löschen E-Mail eintippen
            <input [(ngModel)]="deleteConfirm" [placeholder]="d.user.email" />
          </label>
          <button class="danger solid" [disabled]="deleteConfirm !== d.user.email" (click)="remove()">Konto und alle Daten löschen</button>
        </div>
      </section>
    }
  `,
  styles: `
    .head { margin-top: 10px; align-items: flex-start; }
    section.card { margin-bottom: 16px; }
    .dot { display: inline-block; width: 10px; height: 10px; border-radius: 50%; margin-right: 8px; vertical-align: middle; }
    .error, .notice { margin: 10px 0; }
    .danger-zone { border-color: #f0c5c5; }
  `,
})
export class UserDetailPage {
  private readonly api = inject(ApiService);
  private readonly router = inject(Router);
  readonly id = input.required<string>();
  readonly d = signal<UserDetail | null>(null);
  readonly error = signal('');
  readonly notice = signal('');
  untilDate = '';
  pushTitle = 'Dorroo';
  pushBody = '';
  deleteConfirm = '';

  name = userName;
  date = fmtDate;
  dateTime = fmtDateTime;
  rel = fmtRelative;
  n = fmtNum;
  secs = fmtSeconds;

  constructor() {
    effect(() => {
      const id = +this.id();
      this.api.user(id).subscribe({ next: (d) => this.d.set(d), error: (e) => this.error.set(errorMessage(e)) });
    });
  }

  private get userId(): number {
    return +this.id();
  }

  private run(obs: Observable<UserDetail>, msg: string): void {
    this.error.set('');
    this.notice.set('');
    obs.subscribe({
      next: (d) => { this.d.set(d); this.notice.set(msg); },
      error: (e) => this.error.set(errorMessage(e)),
    });
  }

  schedule(days: number | null, time: string | null): string {
    if (!days) return 'auf Abruf';
    const names = WEEKDAYS.filter((_, i) => (days & (1 << i)) !== 0);
    return (days === 127 ? 'täglich' : names.join(', ')) + (time ? ` ${time}` : '');
  }

  addDays(days: number): void {
    this.run(this.api.setPlan(this.userId, { plan: 'PREMIUM', addDays: days }), `Premium um ${days} Tage verlängert`);
  }
  unlimited(): void {
    this.run(this.api.setPlan(this.userId, { plan: 'PREMIUM', premiumUntil: null }), 'Premium unbegrenzt vergeben');
  }
  setUntil(): void {
    const until = new Date(this.untilDate + 'T23:59:59').toISOString();
    this.run(this.api.setPlan(this.userId, { plan: 'PREMIUM', premiumUntil: until }), `Premium bis ${fmtDate(until)}`);
  }
  toFree(): void {
    this.run(this.api.setPlan(this.userId, { plan: 'FREE' }), 'Auf Free gesetzt');
  }
  setRole(role: 'USER' | 'ADMIN'): void {
    this.run(this.api.setRole(this.userId, role),
      role === 'ADMIN' ? 'Ist jetzt Admin und kann sich im Dashboard anmelden' : 'Admin-Rolle entzogen');
  }
  block(blocked: boolean): void {
    this.run(this.api.block(this.userId, blocked), blocked ? 'Gesperrt und abgemeldet' : 'Entsperrt');
  }
  logoutEverywhere(): void {
    this.run(this.api.logoutUser(this.userId), 'Auf allen Geräten abgemeldet');
  }
  sendPush(): void {
    this.error.set('');
    this.api.pushUser(this.userId, this.pushTitle, this.pushBody).subscribe({
      next: (r) => this.notice.set(`Push an ${r.sent} von ${r.devices} Geräten zugestellt${r.errors.length ? ' · Fehler: ' + r.errors.join(', ') : ''}`),
      error: (e) => this.error.set(errorMessage(e)),
    });
  }
  remove(): void {
    this.api.deleteUser(this.userId).subscribe({
      next: () => this.router.navigate(['/users']),
      error: (e) => this.error.set(errorMessage(e)),
    });
  }
}
