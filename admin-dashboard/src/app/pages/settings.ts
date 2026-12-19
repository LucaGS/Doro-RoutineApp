import { ChangeDetectionStrategy, Component, computed, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { ApiService, errorMessage } from '../core/api.service';
import { SettingView } from '../core/models';
import { fmtDateTime } from '../shared/format';

@Component({
  selector: 'app-settings',
  imports: [FormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="row">
      <div>
        <h1>Einstellungen</h1>
        <p class="sub">Preise, Free-Limits und Hinweise. Die App kann sie über <code>GET /api/v1/app-config</code> abrufen.</p>
      </div>
      <span class="spacer"></span>
      <button class="primary" (click)="save()" [disabled]="!dirty() || saving()">{{ saving() ? 'Speichern …' : 'Änderungen speichern' }}</button>
    </div>
    @if (error()) { <div class="error">{{ error() }}</div> }
    @if (notice()) { <div class="notice">{{ notice() }}</div> }
    @for (g of groups(); track g.name) {
      <section class="card">
        <h2>{{ g.name }}</h2>
        @for (s of g.items; track s.key) {
          <div class="setting">
            <div class="meta">
              <div>{{ s.label }}</div>
              <div class="small muted"><code>{{ s.key }}</code>{{ s.updatedAt ? ' · geändert ' + dt(s.updatedAt) : '' }}</div>
            </div>
            <div class="input">
              @switch (s.type) {
                @case ('BOOLEAN') {
                  <label class="toggle"><input type="checkbox" [checked]="values()[s.key] === 'true'" (change)="set(s.key, $any($event.target).checked ? 'true' : 'false')" /> {{ values()[s.key] === 'true' ? 'An' : 'Aus' }}</label>
                }
                @case ('NUMBER') {
                  <input type="number" min="0" step="any" [value]="values()[s.key]" (input)="set(s.key, $any($event.target).value)" />
                }
                @default {
                  @if (s.key === 'premium.features' || s.key === 'announcement.text') {
                    <textarea rows="5" [value]="values()[s.key]" (input)="set(s.key, $any($event.target).value)"></textarea>
                  } @else {
                    <input [value]="values()[s.key]" (input)="set(s.key, $any($event.target).value)" />
                  }
                }
              }
            </div>
          </div>
        }
      </section>
    }
  `,
  styles: `
    section.card { margin-bottom: 16px; }
    .setting { display: grid; grid-template-columns: 1fr 320px; gap: 16px; padding: 10px 0; border-bottom: 1px solid var(--grid); align-items: center; }
    .setting:last-child { border-bottom: none; }
    .input input:not([type=checkbox]), .input textarea { width: 100%; }
    .toggle { display: flex; gap: 8px; align-items: center; }
    @media (max-width: 700px) { .setting { grid-template-columns: 1fr; } }
  `,
})
export class SettingsPage {
  private readonly api = inject(ApiService);
  readonly settings = signal<SettingView[]>([]);
  readonly values = signal<Record<string, string>>({});
  readonly saving = signal(false);
  readonly error = signal('');
  readonly notice = signal('');
  dt = fmtDateTime;

  readonly groups = computed(() => {
    const map = new Map<string, SettingView[]>();
    for (const s of this.settings()) {
      map.set(s.group, [...(map.get(s.group) ?? []), s]);
    }
    return [...map.entries()].map(([name, items]) => ({ name, items }));
  });

  readonly changes = computed(() => {
    const out: Record<string, string> = {};
    for (const s of this.settings()) {
      if (this.values()[s.key] !== s.value) out[s.key] = this.values()[s.key];
    }
    return out;
  });
  readonly dirty = computed(() => Object.keys(this.changes()).length > 0);

  constructor() {
    this.api.settings().subscribe({ next: (s) => this.apply(s), error: (e) => this.error.set(errorMessage(e)) });
  }

  private apply(s: SettingView[]): void {
    this.settings.set(s);
    this.values.set(Object.fromEntries(s.map((x) => [x.key, x.value])));
  }

  set(key: string, value: string): void {
    this.values.update((v) => ({ ...v, [key]: value }));
    this.notice.set('');
  }

  save(): void {
    this.saving.set(true);
    this.error.set('');
    this.api.saveSettings(this.changes()).subscribe({
      next: (s) => { this.apply(s); this.saving.set(false); this.notice.set('Gespeichert'); },
      error: (e) => { this.error.set(errorMessage(e)); this.saving.set(false); },
    });
  }
}
