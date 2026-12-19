import { HttpClient } from '@angular/common/http';
import { Injectable, computed, inject, signal } from '@angular/core';
import { Router } from '@angular/router';
import { Observable, tap } from 'rxjs';
import { LoginResult } from './models';

const STORAGE_KEY = 'dorroo-admin-session';

@Injectable({ providedIn: 'root' })
export class AuthService {
  private readonly http = inject(HttpClient);
  private readonly router = inject(Router);
  private readonly session = signal<LoginResult | null>(this.load());

  readonly email = computed(() => this.session()?.email ?? '');
  readonly loggedIn = computed(() => this.isValid(this.session()));

  get token(): string | null {
    const s = this.session();
    return this.isValid(s) ? s!.token : null;
  }

  login(email: string, password: string): Observable<LoginResult> {
    return this.http.post<LoginResult>('/api/v1/admin/auth/login', { email, password }).pipe(
      tap((result) => {
        // sessionStorage: Sitzung endet mit dem Tab, Token liegt nicht dauerhaft im Browser
        sessionStorage.setItem(STORAGE_KEY, JSON.stringify(result));
        this.session.set(result);
      }),
    );
  }

  logout(redirect = true): void {
    sessionStorage.removeItem(STORAGE_KEY);
    this.session.set(null);
    if (redirect) {
      this.router.navigate(['/login']);
    }
  }

  private load(): LoginResult | null {
    try {
      const raw = sessionStorage.getItem(STORAGE_KEY);
      const parsed = raw ? (JSON.parse(raw) as LoginResult) : null;
      return this.isValid(parsed) ? parsed : null;
    } catch {
      return null;
    }
  }

  private isValid(s: LoginResult | null): boolean {
    return !!s && !!s.token && new Date(s.expiresAt).getTime() > Date.now();
  }
}
