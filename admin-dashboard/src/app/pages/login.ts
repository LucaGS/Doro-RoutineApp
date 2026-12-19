import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { errorMessage } from '../core/api.service';

@Component({
  selector: 'app-login',
  imports: [FormsModule],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main>
      <form class="card" (ngSubmit)="submit()">
        <div class="brand">Dorroo <span>Admin</span></div>
        <label class="field">E-Mail
          <input type="email" name="email" autocomplete="username" [(ngModel)]="email" required />
        </label>
        <label class="field">Passwort
          <input type="password" name="password" autocomplete="current-password" [(ngModel)]="password" required />
        </label>
        <div class="small muted">Mit deinem Dorroo-Konto. Nur Konten mit Admin-Rolle haben Zugang.</div>
        @if (error()) { <div class="error">{{ error() }}</div> }
        <button class="primary" type="submit" [disabled]="busy() || !email || !password">
          {{ busy() ? 'Anmelden …' : 'Anmelden' }}
        </button>
      </form>
    </main>
  `,
  styles: `
    main { min-height: 100vh; display: grid; place-items: center; padding: 16px; }
    form { width: 100%; max-width: 360px; display: flex; flex-direction: column; gap: 14px; padding: 28px; }
    .brand { font-size: 22px; font-weight: 700; margin-bottom: 6px; }
    .brand span { color: var(--accent); }
    button { justify-content: center; padding: 10px; }
  `,
})
export class LoginPage {
  private readonly auth = inject(AuthService);
  private readonly router = inject(Router);
  email = '';
  password = '';
  readonly busy = signal(false);
  readonly error = signal('');

  submit(): void {
    this.busy.set(true);
    this.error.set('');
    this.auth.login(this.email, this.password).subscribe({
      next: () => this.router.navigate(['/overview']),
      error: (e) => {
        this.busy.set(false);
        this.error.set(e.status === 401 ? 'E-Mail oder Passwort falsch, oder das Konto ist kein Admin' : errorMessage(e));
      },
    });
  }
}
