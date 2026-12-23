import { Injectable, signal } from '@angular/core';
import { HttpClient } from '@angular/common/http';
import { Router } from '@angular/router';
import { tap } from 'rxjs';
import { environment } from '../../environments/environment';

interface AuthUser { userName: string; userFirstName?: string; userLastName?: string; roles?: string[]; }
interface LoginResponse { jwtToken: string; user: AuthUser; }
interface StoredSession { accessToken: string; user: AuthUser; }

@Injectable({ providedIn: 'root' })
export class AuthService {
  private static readonly sessionKey = 'veynax.auth.session.v1';
  private readonly accessToken = signal<string | null>(null);
  readonly user = signal<AuthUser | null>(null);

  constructor(private readonly http: HttpClient, private readonly router: Router) {
    this.restoreSession();
  }

  get token(): string | null {
    const token = this.accessToken();
    if (token && !this.hasValidExpiry(token)) {
      this.clearSession();
      return null;
    }
    return token;
  }

  get authenticated(): boolean { return this.token !== null; }

  login(username: string, password: string) {
    return this.http.post<LoginResponse>(`${environment.apiBaseUrl}/auth/signin`, { username, password }).pipe(
      tap(response => {
        if (!response?.jwtToken || !response.user || !this.hasValidExpiry(response.jwtToken)) {
          this.clearSession();
          throw new Error('The sign-in response did not contain a valid, expiring access token.');
        }
        this.accessToken.set(response.jwtToken);
        this.user.set(response.user);
        this.persistSession({ accessToken: response.jwtToken, user: response.user });
      })
    );
  }

  signOut(): void {
    this.clearSession();
    void this.router.navigateByUrl('/login');
  }

  clearSession(): void {
    this.accessToken.set(null);
    this.user.set(null);
    try { sessionStorage.removeItem(AuthService.sessionKey); } catch { /* storage may be unavailable */ }
  }

  private restoreSession(): void {
    try {
      const raw = sessionStorage.getItem(AuthService.sessionKey);
      if (!raw) return;
      const session = JSON.parse(raw) as StoredSession;
      if (!session.accessToken || !session.user || !this.hasValidExpiry(session.accessToken)) {
        this.clearSession();
        return;
      }
      this.accessToken.set(session.accessToken);
      this.user.set(session.user);
    } catch {
      this.clearSession();
    }
  }

  private persistSession(session: StoredSession): void {
    try { sessionStorage.setItem(AuthService.sessionKey, JSON.stringify(session)); } catch { /* keep this tab's in-memory session if browser storage is blocked */ }
  }

  private hasValidExpiry(token: string): boolean {
    try {
      const payload = token.split('.')[1];
      if (!payload) return false;
      const base64 = payload.replace(/-/g, '+').replace(/_/g, '/').padEnd(Math.ceil(payload.length / 4) * 4, '=');
      const bytes = Uint8Array.from(atob(base64), char => char.charCodeAt(0));
      const claims = JSON.parse(new TextDecoder().decode(bytes)) as { exp?: number };
      return typeof claims.exp === 'number' && claims.exp * 1000 > Date.now();
    } catch {
      return false;
    }
  }
}
