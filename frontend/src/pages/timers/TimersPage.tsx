import React, { useEffect, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Play, Pause, Square, Timer, Clock, AlertCircle } from 'lucide-react';
import { api } from '../../services/api';
import { ActivityInstanceDto, PagedResult, WorkflowInstanceDto } from '../../types';
import { useAuth } from '../../hooks/useAuth';
import { getStatusBadgeClass } from '../../utils/format';
import { useAlert } from '../../components/modals/AlertModal';

interface TimerSession {
  id: number;
  activityInstanceId: number;
  sessionStartedAt: string;
  sessionEndedAt: string | null;
  endReason: string | null;
}

interface TimerSummary {
  activityInstanceId: number;
  timerDurationMinutes: number | null;
  allowPause: boolean;
  isRunning: boolean;
  activeMinutes: number;
  remainingMinutes: number;
  isOverdue: boolean;
  sessions: TimerSession[];
}

function useNowTick(enabled: boolean): number {
  const [now, setNow] = useState(() => Date.now());
  useEffect(() => {
    if (!enabled) return;
    const id = window.setInterval(() => setNow(Date.now()), 1000);
    return () => window.clearInterval(id);
  }, [enabled]);
  return now;
}

function formatHMS(totalSeconds: number): string {
  const safe = Math.max(0, Math.floor(totalSeconds));
  const h = Math.floor(safe / 3600);
  const m = Math.floor((safe % 3600) / 60);
  const s = safe % 60;
  return [h, m, s].map((v) => String(v).padStart(2, '0')).join(':');
}

function formatTimeShort(iso?: string | null): string {
  if (!iso) return '—';
  return new Date(iso).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

function computeActiveSeconds(sessions: TimerSession[], nowMs: number): number {
  return sessions.reduce((acc, s) => {
    const start = new Date(s.sessionStartedAt).getTime();
    const end = s.sessionEndedAt ? new Date(s.sessionEndedAt).getTime() : nowMs;
    return acc + Math.max(0, (end - start) / 1000);
  }, 0);
}

const TimerCard: React.FC<{ activity: ActivityInstanceDto }> = ({ activity }) => {
  const qc = useQueryClient();
  const { showAlert } = useAlert();

  const { data: summary, isLoading: summaryLoading } = useQuery<TimerSummary>({
    queryKey: ['timer-summary', activity.id],
    queryFn: async () => (await api.get(`/timers/${activity.id}`)).data,
    refetchInterval: 15000,
    refetchOnMount: 'always',
  });

  const now = useNowTick(Boolean(summary?.isRunning));

  const op = useMutation({
    mutationFn: (action: 'start' | 'pause' | 'stop') => api.post(`/timers/${activity.id}/${action}`),
    onSuccess: (_res, action) => {
      const label = action === 'start' ? 'Started / Resumed' : action === 'pause' ? 'Paused' : 'Stopped';
      showAlert('success', `Timer ${label}`, `Timer for "${activity.activityName}" has been updated.`);
      qc.invalidateQueries({ queryKey: ['timer-summary', activity.id] });
      qc.invalidateQueries({ queryKey: ['my-activities'] });
      qc.invalidateQueries({ queryKey: ['timer-runs'] });
    },
  });

  const sessions = summary?.sessions ?? [];
  const activeSeconds = summary ? computeActiveSeconds(sessions, now) : 0;
  const limitSeconds = (summary?.timerDurationMinutes ?? 0) * 60;
  const remainingSeconds = limitSeconds > 0 ? Math.max(0, limitSeconds - activeSeconds) : 0;
  const isOverdue = limitSeconds > 0 && activeSeconds > limitSeconds;
  const pct = limitSeconds > 0 ? Math.min(100, Math.round((activeSeconds / limitSeconds) * 100)) : 0;
  const canOperate = ['READY', 'IN_PROGRESS', 'PAUSED', 'CHANGES_REQUESTED'].includes(activity.status);

  return (
    <div className="card p-5">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <div className="flex items-center gap-2 text-xs font-bold text-[#9a5b06]">
            <Timer className="h-3.5 w-3.5" /> {activity.stepCode} • TIMER • {activity.allowPause ? 'PAUSABLE' : 'NO PAUSE'}
          </div>
          <div className="mt-0.5 text-base font-bold text-gray-900">{activity.activityName}</div>
          <div className="text-xs text-gray-500">Owner: {activity.assigneeName || 'Unassigned'}</div>
        </div>
        <div className="flex items-center gap-2">
          {summary?.isRunning && (
            <span className="inline-flex items-center gap-1.5 rounded-full bg-[#edf7f1] px-2.5 py-0.5 text-[11px] font-semibold text-[#166534]">
              <span className="h-1.5 w-1.5 rounded-full bg-[#166534]" /> RUNNING
            </span>
          )}
          <span className={`badge ${getStatusBadgeClass(activity.status)}`}>{activity.status}</span>
        </div>
      </div>

      {/* Live Stopwatch Strip */}
      <div className="mt-4 grid grid-cols-3 gap-3 rounded-lg border border-gray-200 bg-gray-50 p-3 text-center">
        <div>
          <div className="text-[11px] font-medium text-gray-500">Active Working Time</div>
          <div className={`stat-value mt-0.5 font-mono text-lg font-bold ${isOverdue ? 'text-[#9f1239]' : 'text-gray-900'}`}>
            {summaryLoading && !summary ? '--:--:--' : formatHMS(activeSeconds)}
          </div>
        </div>
        <div>
          <div className="text-[11px] font-medium text-gray-500">Limit</div>
          <div className="stat-value mt-0.5 font-mono text-lg font-bold text-gray-900">
            {summaryLoading && !summary ? '--:--:--' : summary?.timerDurationMinutes ? formatHMS(limitSeconds) : '—'}
          </div>
        </div>
        <div>
          <div className="text-[11px] font-medium text-gray-500">{isOverdue ? 'Overdue By' : 'Remaining'}</div>
          <div className={`stat-value mt-0.5 font-mono text-lg font-bold ${isOverdue ? 'text-[#9f1239]' : 'text-blue-600'}`}>
            {summaryLoading && !summary
              ? '--:--:--'
              : summary?.timerDurationMinutes
                ? formatHMS(isOverdue ? activeSeconds - limitSeconds : remainingSeconds)
                : '—'}
          </div>
        </div>
      </div>

      {limitSeconds > 0 && (
        <div className="mt-3">
          <div className="h-1.5 w-full rounded-full bg-gray-100">
            <div
              className={`h-1.5 rounded-full transition-all ${isOverdue ? 'bg-[#9f1239]' : 'bg-blue-600'}`}
              style={{ width: `${pct}%` }}
            />
          </div>
        </div>
      )}

      {/* Action Buttons — mutually exclusive to prevent duplicate open sessions */}
      <div className="mt-4 flex flex-wrap items-center gap-2">
        {!summary?.isRunning && canOperate && (
          <button
            className="btn-primary py-1.5 text-xs"
            disabled={op.isPending}
            onClick={() => op.mutate('start')}
          >
            <Play className="h-3.5 w-3.5" /> {sessions.length > 0 ? 'Resume Timer' : 'Start Timer'}
          </button>
        )}
        {summary?.isRunning && activity.allowPause && (
          <button
            className="btn-secondary py-1.5 text-xs"
            disabled={op.isPending}
            onClick={() => op.mutate('pause')}
          >
            <Pause className="h-3.5 w-3.5" /> Pause
          </button>
        )}
        {summary?.isRunning && (
          <button
            className="btn-secondary py-1.5 text-xs text-red-700 hover:bg-red-50"
            disabled={op.isPending}
            onClick={() => op.mutate('stop')}
          >
            <Square className="h-3.5 w-3.5" /> Stop
          </button>
        )}
      </div>

      {/* Session History */}
      {sessions.length > 0 && (
        <div className="mt-4 border-t border-gray-100 pt-3">
          <div className="mb-1.5 text-[11px] font-semibold uppercase tracking-wide text-gray-400">
            Work Sessions ({sessions.length})
          </div>
          <div className="space-y-1">
            {sessions.slice(-4).reverse().map((s) => {
              const durSec =
                ((s.sessionEndedAt ? new Date(s.sessionEndedAt).getTime() : now) -
                  new Date(s.sessionStartedAt).getTime()) /
                1000;
              return (
                <div key={s.id} className="flex items-center justify-between text-[11px] text-gray-500">
                  <span className="font-mono">
                    {formatTimeShort(s.sessionStartedAt)} – {s.sessionEndedAt ? formatTimeShort(s.sessionEndedAt) : 'Running'}
                  </span>
                  <span className="flex items-center gap-2">
                    <span className="font-mono font-semibold text-gray-900">{formatHMS(durSec)}</span>
                    <span className="rounded bg-gray-100 px-1.5 py-0.5 text-[10px] font-medium text-gray-700">
                      {s.endReason ?? 'ACTIVE'}
                    </span>
                  </span>
                </div>
              );
            })}
          </div>
        </div>
      )}
    </div>
  );
};

const StandardSlaCard: React.FC<{ activity: ActivityInstanceDto }> = ({ activity }) => {
  const hasWindow = Boolean(activity.startedAt && activity.dueAt);
  const now = useNowTick(hasWindow && !['COMPLETED', 'CANCELLED'].includes(activity.status));

  const startMs = activity.startedAt ? new Date(activity.startedAt).getTime() : 0;
  const dueMs = activity.dueAt ? new Date(activity.dueAt).getTime() : 0;
  const totalSec = hasWindow ? Math.max(1, (dueMs - startMs) / 1000) : 0;
  const elapsedSec = hasWindow ? Math.max(0, (now - startMs) / 1000) : 0;
  const remainingSec = hasWindow ? (dueMs - now) / 1000 : 0;
  const isOverdue = hasWindow && remainingSec < 0 && !['COMPLETED', 'CANCELLED'].includes(activity.status);
  const pct = hasWindow ? Math.min(100, Math.round((elapsedSec / totalSec) * 100)) : 0;

  return (
    <div className="card p-5">
      <div className="flex flex-wrap items-center justify-between gap-2">
        <div>
          <div className="flex items-center gap-2 text-xs font-bold text-blue-600">
            <Clock className="h-3.5 w-3.5" /> {activity.stepCode} • STANDARD SLA
          </div>
          <div className="mt-0.5 text-base font-bold text-gray-900">{activity.activityName}</div>
          <div className="text-xs text-gray-500">Owner: {activity.assigneeName || 'Unassigned'}</div>
        </div>
        <span className={`badge ${getStatusBadgeClass(activity.status)}`}>{activity.status}</span>
      </div>

      {hasWindow ? (
        <>
          <div className="mt-4 grid grid-cols-3 gap-3 rounded-lg border border-gray-200 bg-gray-50 p-3 text-center">
            <div>
              <div className="text-[11px] font-medium text-gray-500">Time Window</div>
              <div className="mt-0.5 font-mono text-xs font-bold text-gray-900">
                {formatTimeShort(activity.startedAt)} – {formatTimeShort(activity.dueAt)}
              </div>
            </div>
            <div>
              <div className="text-[11px] font-medium text-gray-500">Elapsed</div>
              <div className="stat-value mt-0.5 font-mono text-sm font-bold text-gray-900">
                {formatHMS(elapsedSec)}
              </div>
            </div>
            <div>
              <div className="text-[11px] font-medium text-gray-500">{isOverdue ? 'Overdue By' : 'SLA Left'}</div>
              <div className={`stat-value mt-0.5 font-mono text-sm font-bold ${isOverdue ? 'text-[#9f1239]' : 'text-[#166534]'}`}>
                {formatHMS(Math.abs(remainingSec))}
              </div>
            </div>
          </div>

          <div className="mt-3">
            <div className="h-1.5 w-full rounded-full bg-gray-100">
              <div
                className={`h-1.5 rounded-full transition-all ${isOverdue ? 'bg-[#9f1239]' : 'bg-[#166534]'}`}
                style={{ width: `${pct}%` }}
              />
            </div>
            {isOverdue && (
              <div className="mt-1.5 flex items-center gap-1 text-[11px] font-medium text-[#9f1239]">
                <AlertCircle className="h-3.5 w-3.5" /> SLA deadline exceeded
              </div>
            )}
          </div>
        </>
      ) : (
        <div className="mt-4 rounded-lg border border-dashed border-gray-200 bg-gray-50 px-3 py-2.5 text-xs text-gray-500">
          SLA time window starts automatically once this activity is started.
        </div>
      )}
    </div>
  );
};

export const TimersPage: React.FC = () => {
  const { isAdmin } = useAuth();

  const { data: adminRuns } = useQuery<PagedResult<WorkflowInstanceDto>>({
    queryKey: ['timer-runs'],
    queryFn: async () => (await api.get('/workflow-instances', { params: { pageSize: 50 } })).data,
    enabled: isAdmin,
    refetchOnMount: 'always',
  });

  const { data: myActs } = useQuery<ActivityInstanceDto[]>({
    queryKey: ['my-timer-acts'],
    queryFn: async () => (await api.get('/activity-instances/mine')).data,
    enabled: !isAdmin,
    refetchOnMount: 'always',
  });

  const allActivities = isAdmin
    ? (adminRuns?.items ?? []).flatMap((w) => w.activities)
    : (myActs ?? []);

  const timerActivities = allActivities.filter((a) => a.activityType === 'TIMER');
  const standardActive = allActivities.filter(
    (a) => a.activityType === 'STANDARD' && ['IN_PROGRESS', 'IN_REVIEW', 'READY', 'CHANGES_REQUESTED'].includes(a.status),
  );

  return (
    <div className="page-fade space-y-8">
      <div>
        <h1 className="text-2xl font-bold text-gray-900">Timers & SLA Tracking</h1>
        <p className="text-sm text-gray-500">
          Live working duration for <strong>TIMER</strong> activities (paused intervals excluded) and real-time SLA windows for <strong>STANDARD</strong> activities.
        </p>
      </div>

      {/* TIMER section */}
      <section className="space-y-3">
        <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
          Active Timer Activities ({timerActivities.length})
        </h2>
        <div className="grid gap-4 md:grid-cols-2">
          {timerActivities.map((a) => <TimerCard key={a.id} activity={a} />)}
        </div>
        {timerActivities.length === 0 && (
          <div className="card p-6 text-center text-sm text-gray-500">No TIMER activities assigned yet.</div>
        )}
      </section>

      {/* STANDARD SLA section */}
      <section className="space-y-3">
        <h2 className="text-sm font-semibold uppercase tracking-wide text-gray-500">
          Standard Activity SLA Windows ({standardActive.length})
        </h2>
        <div className="grid gap-4 md:grid-cols-2">
          {standardActive.map((a) => <StandardSlaCard key={a.id} activity={a} />)}
        </div>
        {standardActive.length === 0 && (
          <div className="card p-6 text-center text-sm text-gray-500">No active STANDARD activities right now.</div>
        )}
      </section>
    </div>
  );
};
