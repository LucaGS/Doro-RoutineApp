import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, errorMessage } from '../core/api.service';
import { PushCampaign, SegmentView } from '../core/models';
import { fmtDateTime } from '../shared/format';

@Component({
  selector: 'app-campaigns',
  imports: [FormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <h1>Push-Kampagnen</h1>
    <p class="sub">Nachricht an eine Zielgruppe schicken: Premium bewerben, inaktive Benutzer zurückholen, Neuigkeiten ankündigen.</p>
    @if (error()) { <div class="error">{{ error() }}</div> }

    <section class="card stack">
      <h2>Neue Kampagne</h2>
      <label class="field">Zielgruppe
        <select [(ngModel)]="segment" (change)="audience.set(null); confirming.set(false)">
          @for (s of segments(); track s.key) {
            <option [value]="s.key">{{ s.label }} ({{ s.users }} Benutzer mit Push)</option>
          }
        </select>
      </label>
      <label class="field">Titel <input [(ngModel)]="title" maxlength="100" placeholder="z. B. Dorroo Premium ist da" /></label>
      <label class="field">Text <textarea rows="3" [(ngModel)]="body" maxlength="500" placeholder="Was die Benutzer lesen sollen"></textarea></label>
      <div class="preview">
        <div class="small muted">Vorschau</div>
        <div class="push"><strong>{{ title || 'Titel' }}</strong><div>{{ body || 'Text der Nachricht' }}</div></div>
      </div>
      <div class="row">
        <button (click)="dryRun()" [disabled]="!valid()">Empfänger zählen</button>
        @if (!confirming()) {
          <button class="primary" (click)="confirming.set(true)" [disabled]="!valid()">Senden …</button>
        } @else {
          <button class="danger solid" (click)="send()" [disabled]="sending()">{{ sending() ? 'Sende …' : 'Jetzt an ' + segmentLabel() + ' senden' }}</button>
          <button (click)="confirming.set(false)">Abbrechen</button>
        }
        @if (audience() !== null) { <span class="muted">{{ audience() }} Empfänger</span> }
      </div>
      @if (notice()) { <div class="notice">{{ notice() }}</div> }
    </section>

    <section class="card">
      <h2>Verlauf</h2>
      <table class="data">
        <thead><tr><th>Gesendet</th><th>Zielgruppe</th><th>Nachricht</th><th class="num">Benutzer</th><th class="num">Zugestellt</th><th class="num">Fehler</th></tr></thead>
        <tbody>
          @for (c of campaigns(); track c.id) {
            <tr>
              <td>{{ dt(c.createdAt) }}</td>
              <td>{{ label(c.segment) }}</td>
              <td><strong>{{ c.title }}</strong><div class="small muted">{{ c.body }}</div></td>
              <td class="num">{{ c.users }}</td>
              <td class="num">{{ c.sent }}/{{ c.devices }}</td>
              <td class="num">{{ c.failed }}</td>
            </tr>
          } @empty { <tr><td colspan="6" class="muted">Noch keine Kampagnen</td></tr> }
        </tbody>
      </table>
    </section>
  `,
  styles: `
    section.card { margin-bottom: 16px; }
    .preview { background: var(--bg); padding: 12px; border-radius: 10px; }
    .push { background: var(--surface); border-radius: 12px; padding: 10px 12px; margin-top: 6px; max-width: 380px; box-shadow: 0 1px 3px rgba(0,0,0,.08); }
  `,
})
export class CampaignsPage {
  private readonly api = inject(ApiService);
  readonly segments = signal<SegmentView[]>([]);
  readonly campaigns = signal<PushCampaign[]>([]);
  readonly audience = signal<number | null>(null);
  readonly confirming = signal(false);
  readonly sending = signal(false);
  readonly error = signal('');
  readonly notice = signal('');
  segment = 'ALL';
  title = '';
  body = '';
  dt = fmtDateTime;

  constructor() {
    this.api.segments().subscribe({ next: (s) => this.segments.set(s), error: (e) => this.error.set(errorMessage(e)) });
    this.loadCampaigns();
  }

  valid(): boolean {
    return !!this.title.trim() && !!this.body.trim();
  }

  label(key: string): string {
    return this.segments().find((s) => s.key === key)?.label ?? key;
  }

  segmentLabel(): string {
    return this.label(this.segment);
  }

  private loadCampaigns(): void {
    this.api.campaigns().subscribe({ next: (c) => this.campaigns.set(c) });
  }

  dryRun(): void {
    this.api.sendCampaign({ title: this.title, body: this.body, segment: this.segment, dryRun: true })
      .subscribe({ next: (r) => this.audience.set(r.users), error: (e) => this.error.set(errorMessage(e)) });
  }

  send(): void {
    this.sending.set(true);
    this.error.set('');
    this.api.sendCampaign({ title: this.title, body: this.body, segment: this.segment, dryRun: false }).subscribe({
      next: (r) => {
        this.notice.set(`An ${r.users} Benutzer gesendet: ${r.sent} von ${r.devices} Geräten zugestellt, ${r.failed} Fehler`);
        this.sending.set(false);
        this.confirming.set(false);
        this.title = ''; this.body = '';
        this.loadCampaigns();
      },
      error: (e) => { this.error.set(errorMessage(e)); this.sending.set(false); },
    });
  }
}
