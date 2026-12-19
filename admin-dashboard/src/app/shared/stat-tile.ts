import { ChangeDetectionStrategy, Component, input } from '@angular/core';

@Component({
  selector: 'app-stat',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="label">{{ label() }}</div>
    <div class="value">{{ value() }}</div>
    @if (hint()) { <div class="hint">{{ hint() }}</div> }
  `,
  styles: `
    :host { display: block; background: var(--surface); border: 1px solid var(--border); border-radius: 12px; padding: 14px 16px; }
    .label { font-size: 12px; color: var(--text-2); text-transform: uppercase; letter-spacing: .04em; }
    .value { font-size: 26px; font-weight: 650; margin-top: 4px; font-variant-numeric: tabular-nums; }
    .hint { font-size: 12px; color: var(--text-2); margin-top: 2px; }
  `,
})
export class StatTile {
  readonly label = input.required<string>();
  readonly value = input.required<string>();
  readonly hint = input<string>('');
}
