import { ChangeDetectionStrategy, Component } from '@angular/core';

/** Das Dorroo-Zeichen: abgerundetes Quadrat mit Haken, wie das App-Symbol. */
@Component({
  selector: 'app-logo',
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <svg viewBox="0 0 32 32" aria-hidden="true">
      <rect width="32" height="32" rx="9" fill="#14a397" />
      <rect x="7" y="7" width="18" height="18" rx="5" fill="none" stroke="#fff" stroke-width="2.4" />
      <path d="M11.5 16.2l3.2 3.2 6-6.4" fill="none" stroke="#fff" stroke-width="2.6" stroke-linecap="round" stroke-linejoin="round" />
    </svg>
  `,
  styles: `
    :host { display: inline-block; width: 32px; height: 32px; flex: none; }
    svg { display: block; width: 100%; height: 100%; }
  `,
})
export class Logo {}
