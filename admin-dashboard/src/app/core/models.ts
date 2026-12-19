export interface LoginResult { token: string; email: string; expiresAt: string; }

export interface Overview {
  users: number; newUsers7d: number; newUsers30d: number;
  active1d: number; active7d: number; active30d: number;
  premiumUsers: number; premiumShare: number; blockedUsers: number;
  routines: number; activities: number; runsTotal: number; runs30d: number;
  completionRate30d: number; avgRunMinutes30d: number; usersWithPush: number;
  rewardsRedeemed30d: number; promoRedemptions30d: number;
  estimatedMrr: number; currency: string;
}

export interface DayPoint { date: string; signups: number; runs: number; activeUsers: number; redemptions: number; }
export interface Cohort { weekStart: string; size: number; retention: number[]; }
export interface Usage {
  runsByHour: number[]; runsByWeekday: number[];
  routinesPerUser: Record<string, number>; featureAdoption: Record<string, number>;
  avgStepsPerRoutine: number; avgStepMinutes: number;
  popularRoutineNames: { name: string; count: number }[];
}

export type Plan = 'FREE' | 'PREMIUM';

export interface UserSummary {
  id: number; firstname: string | null; lastname: string | null; email: string;
  createdAt: string | null; lastSeenAt: string | null; plan: Plan; premiumUntil: string | null;
  premiumActive: boolean; blocked: boolean; role: 'USER' | 'ADMIN'; routines: number; runs: number; lastRunAt: string | null; devices: number;
}
export interface PageResult<T> { items: T[]; total: number; page: number; size: number; }

export interface RoutineView {
  id: number; name: string; icon: string | null; color: string | null; scheduleDays: number | null;
  scheduleTime: string | null; reminderEnabled: boolean | null; steps: number; minutes: number;
}
export interface RunView {
  id: number; routineName: string; routineIcon: string | null; finishedAt: string;
  plannedSeconds: number | null; actualSeconds: number | null; stepsTotal: number | null;
  stepsDone: number | null; stepsSkipped: number | null;
}
export interface UserDetail {
  user: UserSummary; starsEarned: number; starsSpent: number; rewards: number;
  routines: RoutineView[]; recentRuns: RunView[]; promoCodes: string[];
}
export interface PushResult { devices: number; sent: number; errors: string[]; }

export interface SegmentView { key: string; label: string; users: number; }
export interface PushCampaign {
  id: number; title: string; body: string; segment: string; users: number;
  devices: number; sent: number; failed: number; createdAt: string;
}
export interface CampaignResult { dryRun: boolean; users: number; devices: number; sent: number; failed: number; campaign: PushCampaign | null; }

export interface PromoCode {
  id: number; code: string; premiumDays: number; maxRedemptions: number | null; redemptions: number;
  validUntil: string | null; active: boolean; note: string | null; createdAt: string;
}
export interface PromoRequest {
  code?: string; premiumDays: number; maxRedemptions: number | null; validUntil: string | null; active?: boolean; note?: string;
}
export interface RedemptionView { userId: number; email: string; redeemedAt: string; }

export interface SettingView {
  key: string; label: string; group: string; type: 'TEXT' | 'NUMBER' | 'BOOLEAN';
  value: string; defaultValue: string; updatedAt: string | null;
}
export interface AuditEntry { id: number; actor: string | null; action: string; targetUserId: number | null; details: string | null; createdAt: string; }
