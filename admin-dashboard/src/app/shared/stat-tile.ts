import { ChangeDetectionStrategy, Component, input } from '@angular/core';

/** Eine Kennzahl: große Zahl, darunter was sie bedeutet. Steht in einem .grid-tiles-Panel. */
@Component({
  selector: 'app-stat',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="value" [class.money]="tone() === 'money'">{{ value() }}</div>
    <div class="label">{{ label() }}</div>
    @if (hint()) { <div class="hint">{{ hint() }}</div> }
  `,
  styles: `
    :host { display: block; padding: 18px 20px 16px; }
    .value {
      font-family: var(--font-display); font-optical-sizing: auto; font-size: 34px; line-height: 1;
      font-weight: 650; letter-spacing: -0.02em; font-variant-numeric: tabular-nums;
    }
    .value.money { color: var(--marigold-ink); }
    .label { font-size: 14px; font-weight: 600; margin-top: 8px; }
    .hint { font-size: 13px; color: var(--text-2); margin-top: 1px; }
  `,
})
export class StatTile {
  readonly label = input.required<string>();
  readonly value = input.required<string>();
  readonly hint = input<string>('');
  readonly tone = input<'default' | 'money'>('default');
}
