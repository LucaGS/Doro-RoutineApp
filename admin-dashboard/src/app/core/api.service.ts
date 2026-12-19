import { HttpClient, HttpParams } from '@angular/common/http';
import { Injectable, inject } from '@angular/core';
import { Observable } from 'rxjs';
import {
  AuditEntry, CampaignResult, Cohort, DayPoint, Overview, PageResult, Plan, PromoCode, PromoRequest,
  PushCampaign, PushResult, RedemptionView, SegmentView, SettingView, Usage, UserDetail, UserSummary,
} from './models';

export interface UserQuery {
  q?: string; plan?: string; status?: string; page?: number; size?: number; sort?: string; dir?: string;
}

const BASE = '/api/v1/admin';

function params(query: object): HttpParams {
  let p = new HttpParams();
  for (const [k, v] of Object.entries(query)) {
    if (v !== undefined && v !== null && v !== '') {
      p = p.set(k, String(v));
    }
  }
  return p;
}

@Injectable({ providedIn: 'root' })
export class ApiService {
  private readonly http = inject(HttpClient);

  overview(): Observable<Overview> { return this.http.get<Overview>(`${BASE}/stats/overview`); }
  timeseries(days: number): Observable<DayPoint[]> { return this.http.get<DayPoint[]>(`${BASE}/stats/timeseries`, { params: params({ days }) }); }
  retention(weeks: number): Observable<Cohort[]> { return this.http.get<Cohort[]>(`${BASE}/stats/retention`, { params: params({ weeks }) }); }
  usage(): Observable<Usage> { return this.http.get<Usage>(`${BASE}/stats/usage`); }

  users(query: UserQuery): Observable<PageResult<UserSummary>> {
    return this.http.get<PageResult<UserSummary>>(`${BASE}/users`, { params: params(query) });
  }
  exportUsers(query: UserQuery): Observable<Blob> {
    return this.http.get(`${BASE}/users/export`, { params: params(query), responseType: 'blob' });
  }
  user(id: number): Observable<UserDetail> { return this.http.get<UserDetail>(`${BASE}/users/${id}`); }
  setPlan(id: number, body: { plan: Plan; premiumUntil?: string | null; addDays?: number | null }): Observable<UserDetail> {
    return this.http.put<UserDetail>(`${BASE}/users/${id}/plan`, body);
  }
  setRole(id: number, role: 'USER' | 'ADMIN'): Observable<UserDetail> {
    return this.http.put<UserDetail>(`${BASE}/users/${id}/role`, { role });
  }
  block(id: number, blocked: boolean): Observable<UserDetail> {
    return this.http.post<UserDetail>(`${BASE}/users/${id}/${blocked ? 'block' : 'unblock'}`, {});
  }
  logoutUser(id: number): Observable<UserDetail> { return this.http.post<UserDetail>(`${BASE}/users/${id}/logout`, {}); }
  pushUser(id: number, title: string, body: string): Observable<PushResult> {
    return this.http.post<PushResult>(`${BASE}/users/${id}/push`, { title, body });
  }
  deleteUser(id: number): Observable<void> { return this.http.delete<void>(`${BASE}/users/${id}`); }

  segments(): Observable<SegmentView[]> { return this.http.get<SegmentView[]>(`${BASE}/campaigns/segments`); }
  campaigns(): Observable<PushCampaign[]> { return this.http.get<PushCampaign[]>(`${BASE}/campaigns`); }
  sendCampaign(body: { title: string; body: string; segment: string; dryRun: boolean }): Observable<CampaignResult> {
    return this.http.post<CampaignResult>(`${BASE}/campaigns`, body);
  }

  promoCodes(): Observable<PromoCode[]> { return this.http.get<PromoCode[]>(`${BASE}/promo-codes`); }
  createPromo(body: PromoRequest): Observable<PromoCode> { return this.http.post<PromoCode>(`${BASE}/promo-codes`, body); }
  updatePromo(id: number, body: PromoRequest): Observable<PromoCode> { return this.http.put<PromoCode>(`${BASE}/promo-codes/${id}`, body); }
  deletePromo(id: number): Observable<void> { return this.http.delete<void>(`${BASE}/promo-codes/${id}`); }
  promoRedemptions(id: number): Observable<RedemptionView[]> { return this.http.get<RedemptionView[]>(`${BASE}/promo-codes/${id}/redemptions`); }

  settings(): Observable<SettingView[]> { return this.http.get<SettingView[]>(`${BASE}/settings`); }
  saveSettings(changes: Record<string, string>): Observable<SettingView[]> { return this.http.put<SettingView[]>(`${BASE}/settings`, changes); }

  audit(page = 0): Observable<AuditEntry[]> { return this.http.get<AuditEntry[]>(`${BASE}/audit`, { params: params({ page }) }); }
}

export function errorMessage(err: unknown): string {
  const e = err as { status?: number; error?: { error?: string } };
  if (e?.error && typeof e.error === 'object' && e.error.error) return e.error.error;
  if (e?.status === 0) return 'Backend nicht erreichbar';
  if (e?.status === 429) return 'Zu viele Versuche, bitte später erneut';
  return `Fehler${e?.status ? ' ' + e.status : ''}`;
}
