import { ChangeDetectionStrategy, Component, computed, input, signal } from '@angular/core';

export interface BarDatum { label: string; value: number; tooltip?: string; }

/**
 * Einfaches Säulendiagramm in SVG: eine Reihe, eine Farbe, Hover-Tooltip,
 * Tabellenansicht zum Aufklappen. Keine externe Chart-Bibliothek nötig.
 */
@Component({
  selector: 'app-bar-chart',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <div class="chart" [style.--bar-color]="color()">
      <svg [attr.viewBox]="'0 0 ' + width + ' ' + height()" [style.height.px]="height()" preserveAspectRatio="none" role="img"
           [attr.aria-label]="ariaLabel()" (mouseleave)="hover.set(-1)">
        @for (t of ticks(); track t.y) {
          <line class="grid" [attr.x1]="0" [attr.x2]="width" [attr.y1]="t.y" [attr.y2]="t.y" [class.base]="t.y === height()" />
        }
        @for (b of bars(); track $index) {
          <path class="bar" [class.dim]="hover() >= 0 && hover() !== $index" [attr.d]="b.path" />
          <rect class="hit" [attr.x]="b.slotX" y="0" [attr.width]="b.slotW" [attr.height]="height()"
                (mouseenter)="hover.set($index)" />
        }
      </svg>
      <div class="ylabels" [style.height.px]="height()">
        @for (t of ticks(); track t.y) {
          <span [style.top.%]="t.y / height() * 100">{{ t.label }}</span>
        }
      </div>
      @if (hover() >= 0 && data()[hover()]; as d) {
        <div class="tip" [style.left.%]="tipLeft()">
          <strong>{{ d.label }}</strong><br />{{ d.tooltip ?? format()(d.value) }}
        </div>
      }
      <div class="xlabels">
        @for (d of data(); track $index) {
          <span [style.visibility]="showLabel($index) ? 'visible' : 'hidden'">{{ d.label }}</span>
        }
      </div>
    </div>
    <details class="table-view">
      <summary>Als Tabelle</summary>
      <table>
        <tbody>
          @for (d of data(); track $index) {
            <tr><td>{{ d.label }}</td><td class="num">{{ format()(d.value) }}</td></tr>
          }
        </tbody>
      </table>
    </details>
  `,
  styles: `
    :host { display: block; }
    .chart { position: relative; padding-left: 36px; }
    svg { width: 100%; display: block; overflow: visible; }
    .grid { stroke: var(--grid); stroke-width: 1; vector-effect: non-scaling-stroke; }
    .grid.base { stroke: var(--border-strong); }
    .bar { fill: var(--bar-color, var(--series-1)); transition: opacity .12s; }
    .bar.dim { opacity: .35; }
    .hit { fill: transparent; cursor: crosshair; }
    .ylabels { position: absolute; left: 0; top: 0; width: 32px; }
    .ylabels span { position: absolute; right: 0; transform: translateY(-50%); font-size: 12px; color: var(--text-2); font-variant-numeric: tabular-nums; }
    .xlabels { display: flex; font-size: 12px; color: var(--text-2); margin-top: 6px; font-variant-numeric: tabular-nums; }
    .xlabels span { flex: 1; text-align: center; white-space: nowrap; overflow: visible; min-width: 0; }
    .tip { position: absolute; top: -8px; transform: translate(-50%, -100%); background: var(--pine); color: #fff;
      font-size: 13px; padding: 6px 10px; border-radius: 8px; pointer-events: none; white-space: nowrap; z-index: 2; }
    .table-view { margin-top: 10px; font-size: 13px; color: var(--text-2); }
    .table-view summary { cursor: pointer; }
    .table-view table { margin-top: 6px; border-collapse: collapse; }
    .table-view td { padding: 2px 12px 2px 0; }
    .num { text-align: right; font-variant-numeric: tabular-nums; }
  `,
})
export class BarChart {
  readonly data = input.required<BarDatum[]>();
  readonly color = input<string>('var(--series-1)');
  readonly format = input<(v: number) => string>((v) => v.toLocaleString('de-DE'));
  readonly ariaLabel = input<string>('Diagramm');
  readonly maxLabels = input<number>(10);

  readonly width = 600;
  readonly height = input<number>(180);
  readonly hover = signal(-1);

  private readonly max = computed(() => {
    const m = Math.max(0, ...this.data().map((d) => d.value));
    if (m <= 0) return 1;
    const pow = Math.pow(10, Math.floor(Math.log10(m)));
    const steps = [1, 2, 2.5, 5, 10];
    return (steps.find((s) => s * pow >= m) ?? 10) * pow;
  });

  readonly ticks = computed(() => {
    const max = this.max();
    return [0, 0.5, 1].map((f) => ({
      y: this.height() - f * this.height(),
      label: this.format()(Math.round(max * f * 100) / 100),
    }));
  });

  readonly bars = computed(() => {
    const data = this.data();
    const n = Math.max(1, data.length);
    const slotW = this.width / n;
    const gap = Math.min(4, slotW * 0.25);
    const barW = Math.max(1, slotW - gap);
    const max = this.max();
    return data.map((d, i) => {
      const h = (d.value / max) * this.height();
      const x = i * slotW + gap / 2;
      const y = this.height() - h;
      const r = Math.min(3, barW / 2, h);
      const path = h <= 0 ? '' :
        `M${x},${this.height()} V${y + r} Q${x},${y} ${x + r},${y} H${x + barW - r} Q${x + barW},${y} ${x + barW},${y + r} V${this.height()} Z`;
      return { path, slotX: i * slotW, slotW };
    });
  });

  tipLeft(): number {
    const n = Math.max(1, this.data().length);
    return ((this.hover() + 0.5) / n) * 100;
  }

  showLabel(i: number): boolean {
    const n = this.data().length;
    const every = Math.max(1, Math.ceil(n / this.maxLabels()));
    return i % every === 0 || i === n - 1 && n <= this.maxLabels();
  }
}
