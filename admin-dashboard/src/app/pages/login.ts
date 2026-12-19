import { ChangeDetectionStrategy, Component, inject, signal } from '@angular/core';
import { FormsModule } from '@angular/forms';
import { Router } from '@angular/router';
import { AuthService } from '../core/auth.service';
import { errorMessage } from '../core/api.service';
import { Logo } from '../shared/logo';

@Component({
  selector: 'app-login',
  imports: [FormsModule, Logo],
  changeDetection: ChangeDetectionStrategy.OnPush,
  template: `
    <main>
      <form (ngSubmit)="submit()">
        <div class="brand">
          <app-logo />
          <div>
            <h1>Dorroo Admin</h1>
            <p>Melde dich mit deinem Dorroo-Konto an. Zugang haben nur Konten mit Admin-Rolle.</p>
          </div>
        </div>
        <label class="field">E-Mail
          <input type="email" name="email" autocomplete="username" [(ngModel)]="email" required />
        </label>
        <label class="field">Passwort
          <input type="password" name="password" autocomplete="current-password" [(ngModel)]="password" required />
        </label>
        @if (error()) { <div class="error">{{ error() }}</div> }
        <button class="primary" type="submit" [disabled]="busy() || !email || !password">
          {{ busy() ? 'Anmelden …' : 'Anmelden' }}
        </button>
      </form>
    </main>
  `,
  styles: `
    main { min-height: 100vh; display: grid; place-items: center; padding: 16px; background: var(--pine); }
    form {
      width: 100%; max-width: 380px; display: flex; flex-direction: column; gap: 16px; padding: 32px 28px 28px;
      background: var(--surface); border-radius: 18px;
    }
    .brand { display: flex; flex-direction: column; gap: 14px; margin-bottom: 6px; }
    .brand app-logo { width: 44px; height: 44px; }
    h1 { font-size: 26px; margin: 0 0 6px; }
    .brand p { margin: 0; color: var(--text-2); font-size: 14px; }
    .error { margin: 0; }
    button { justify-content: center; padding: 11px; font-size: 15px; }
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
