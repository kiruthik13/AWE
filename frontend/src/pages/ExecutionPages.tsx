import React, { useEffect, useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Play, Pause, Square, CheckCircle2, Send, AlertTriangle, Plus, XCircle, Clock } from 'lucide-react';
import { api } from '../services/api';
import { ActivityInstanceDto, PagedResult, WorkflowDefDto, WorkflowInstanceDto } from '../types';
import { getStatusBadgeClass } from '../utils/format';
import { useAlert } from '../components/modals/AlertModal';

interface InlineTimerSummary {
  isRunning: boolean;
  allowPause: boolean;
  sessions: { id: number; sessionStartedAt: string; sessionEndedAt: string | null }[];
}

function fmtHMS(totalSeconds: number): string {
  const safe = Math.max(0, Math.floor(totalSeconds));
  const h = Math.floor(safe / 3600);
  const m = Math.floor((safe % 3600) / 60);
  const s = safe % 60;
  return [h, m, s].map((v) => String(v).padStart(2, '0')).join(':');
}

function fmtTime(iso?: string | null): string {
  if (!iso) return '—';
  return new Date(iso).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' });
}

const InlineTimerControls: React.FC<{ activity: ActivityInstanceDto }> = ({ activity }) => {
  const qc = useQueryClient();
  const { showAlert } = useAlert();
  const [now, setNow] = useState(() => Date.now());

  const { data: summary, isLoading: summaryLoading } = useQuery<InlineTimerSummary>({
    queryKey: ['timer-summary', activity.id],
    queryFn: async () => (await api.get(`/timers/${activity.id}`)).data,
    refetchInterval: 15000,
    refetchOnMount: 'always',
  });

  useEffect(() => {
    if (!summary?.isRunning) return;
    const id = window.setInterval(() => setNow(Date.now()), 1000);
    return () => window.clearInterval(id);
  }, [summary?.isRunning]);

  const op = useMutation({
    mutationFn: (action: 'start' | 'pause' | 'stop') => api.post(`/timers/${activity.id}/${action}`),
    onSuccess: (_res, action) => {
      showAlert('success', `Timer ${action === 'start' ? 'Started' : action === 'pause' ? 'Paused' : 'Stopped'}`, `Timer updated for "${activity.activityName}".`);
      qc.invalidateQueries({ queryKey: ['timer-summary', activity.id] });
      qc.invalidateQueries({ queryKey: ['my-activities'] });
    },
  });

  const activeSec = (summary?.sessions ?? []).reduce((acc, s) => {
    const start = new Date(s.sessionStartedAt).getTime();
    const end = s.sessionEndedAt ? new Date(s.sessionEndedAt).getTime() : now;
    return acc + Math.max(0, (end - start) / 1000);
  }, 0);

  return (
    <div className="flex flex-wrap items-center gap-2">
      <span className="inline-flex items-center gap-1.5 rounded-md border border-gray-200 bg-gray-50 px-2.5 py-1 font-mono text-xs font-semibold text-gray-900">
        <Clock className="h-3.5 w-3.5 text-blue-600" /> {summaryLoading && !summary ? '--:--:--' : fmtHMS(activeSec)}
        {summary?.isRunning && <span className="text-[10px] font-bold text-[#166534]">• LIVE</span>}
      </span>

      {!summary?.isRunning && (
        <button className="btn-secondary py-1.5 text-xs" disabled={op.isPending} onClick={() => op.mutate('start')}>
          <Play className="h-3.5 w-3.5" /> {(summary?.sessions?.length ?? 0) > 0 ? 'Resume Timer' : 'Start Timer'}
        </button>
      )}
      {summary?.isRunning && activity.allowPause && (
        <button className="btn-secondary py-1.5 text-xs" disabled={op.isPending} onClick={() => op.mutate('pause')}>
          <Pause className="h-3.5 w-3.5" /> Pause
        </button>
      )}
      {summary?.isRunning && (
        <button className="btn-secondary py-1.5 text-xs text-red-700 hover:bg-red-50" disabled={op.isPending} onClick={() => op.mutate('stop')}>
          <Square className="h-3.5 w-3.5" /> Stop
        </button>
      )}
    </div>
  );
};

export const WorkflowRunsPage: React.FC = () => {
  const qc = useQueryClient();
  const { showAlert, showConfirm } = useAlert();
  const [startForm, setStartForm] = useState({ workflowDefId: '', businessRef: '', requestKey: '' });
  const [assignPick, setAssignPick] = useState<Record<number, string>>({});
  const [remarks, setRemarks] = useState<Record<number, string>>({});

  const { data } = useQuery<PagedResult<WorkflowInstanceDto>>({
    queryKey: ['workflow-instances'],
    queryFn: async () => (await api.get('/workflow-instances', { params: { pageSize: 50 } })).data,
  });

  const { data: publishedWfs } = useQuery<PagedResult<WorkflowDefDto>>({
    queryKey: ['published-workflows'],
    queryFn: async () => (await api.get('/workflows', { params: { status: 'PUBLISHED', pageSize: 50 } })).data,
  });

  const { data: users } = useQuery<PagedResult<{ id: number; displayName: string; isActive: boolean }>>({
    queryKey: ['users-select'],
    queryFn: async () => (await api.get('/users', { params: { pageSize: 100 } })).data,
  });

  const startWf = useMutation({
    mutationFn: () =>
      api.post('/workflow-instances', {
        workflowDefId: Number(startForm.workflowDefId),
        businessRef: startForm.businessRef.trim(),
        requestKey: startForm.requestKey.trim() || `req-${Date.now()}`,
        defaultPriority: 2,
      }),
    onSuccess: (res) => {
      const wf = res.data as WorkflowInstanceDto;
      showAlert('success', 'Workflow Started', `Workflow "${wf.businessRef}" (ID #${wf.id}) is now RUNNING.`);
      setStartForm({ workflowDefId: '', businessRef: '', requestKey: '' });
      qc.invalidateQueries({ queryKey: ['workflow-instances'] });
    },
  });

  const assignMutation = useMutation({
    mutationFn: ({ actId, userId, reason }: { actId: number; userId: number; reason?: string }) =>
      api.post(`/activity-instances/${actId}/assign`, { assigneeId: userId, reason }),
    onSuccess: (_res, vars) => {
      const emp = users?.items.find((u) => u.id === vars.userId);
      setAssignPick((prev) => {
        const next = { ...prev };
        delete next[vars.actId];
        return next;
      });
      showAlert(
        'success',
        vars.reason ? 'Activity Reassigned' : 'Activity Assigned',
        `Assigned to ${emp?.displayName ?? 'employee'} successfully.`,
      );
      qc.invalidateQueries({ queryKey: ['workflow-instances'] });
    },
  });

  const cancelWf = useMutation({
    mutationFn: (id: number) => api.post(`/workflow-instances/${id}/cancel`, { reason: 'Cancelled by administrator' }),
    onSuccess: () => {
      showAlert('info', 'Workflow Cancelled', 'The workflow instance and its pending activities have been cancelled.');
      qc.invalidateQueries({ queryKey: ['workflow-instances'] });
    },
  });

  const reviewMutation = useMutation({
    mutationFn: async ({ actId, decision, note }: { actId: number; decision: 'APPROVED' | 'REJECTED'; note?: string }) => {
      const reviews = (await api.get(`/activity-instances/${actId}/reviews`)).data as { id: number; decision: string }[];
      const pending = reviews.find((r) => r.decision === 'PENDING');
      if (!pending) throw new Error('No pending review found.');
      return api.post(`/activity-instances/${actId}/reviews/${pending.id}/decision`, { decision, remarks: note });
    },
    onSuccess: (_res, vars) => {
      showAlert(
        vars.decision === 'APPROVED' ? 'success' : 'warning',
        vars.decision === 'APPROVED' ? 'Submission Approved' : 'Changes Requested',
        vars.decision === 'APPROVED'
          ? 'The submission is approved. The employee must confirm completion to advance the workflow.'
          : 'The submission was rejected and returned to the employee for correction.',
      );
      qc.invalidateQueries({ queryKey: ['workflow-instances'] });
    },
  });

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900">Workflows, Assignments & Reviews</h1>

      {/* Start new workflow */}
      <div className="card p-5">
        <h2 className="mb-3 text-sm font-semibold text-gray-900">Start New Workflow Instance</h2>
        <div className="grid gap-3 md:grid-cols-4">
          <select className="input" value={startForm.workflowDefId} onChange={(e) => setStartForm({ ...startForm, workflowDefId: e.target.value })}>
            <option value="">Select Published Workflow...</option>
            {(publishedWfs?.items ?? []).map((w) => (
              <option key={w.id} value={w.id}>{w.name} (v{w.version})</option>
            ))}
          </select>
          <input className="input" placeholder="Business Ref (e.g. INV-2026-101)" value={startForm.businessRef} onChange={(e) => setStartForm({ ...startForm, businessRef: e.target.value })} />
          <input className="input" placeholder="Request Key (optional)" value={startForm.requestKey} onChange={(e) => setStartForm({ ...startForm, requestKey: e.target.value })} />
          <button
            className="btn-primary justify-center"
            disabled={startWf.isPending || !startForm.workflowDefId || !startForm.businessRef.trim()}
            onClick={() => startWf.mutate()}
          >
            <Plus className="h-4 w-4" /> {startWf.isPending ? 'Starting...' : 'Start Workflow'}
          </button>
        </div>
      </div>

      {/* Runs list */}
      <div className="space-y-4">
        {(data?.items ?? []).map((wf) => (
          <div key={wf.id} className="card p-5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <div className="font-bold text-gray-900">
                  {wf.businessRef} <span className="text-xs font-normal text-gray-500">({wf.workflowName} v{wf.workflowVersion})</span>
                </div>
                <div className="text-xs text-gray-500">Request Key: <span className="font-mono">{wf.requestKey}</span></div>
              </div>
              <div className="flex items-center gap-3">
                <div className="text-sm font-semibold text-blue-600">{wf.progressPercent}%</div>
                <span className={`badge ${getStatusBadgeClass(wf.status)}`}>{wf.status}</span>
                {wf.status === 'RUNNING' && (
                  <button
                    className="btn-secondary py-1 text-xs text-red-700 hover:bg-red-50"
                    onClick={() =>
                      showConfirm(
                        'Cancel Workflow?',
                        `Are you sure you want to cancel "${wf.businessRef}"? All pending activities will be cancelled.`,
                        () => cancelWf.mutate(wf.id),
                        { type: 'error', confirmLabel: 'Yes, Cancel', cancelLabel: 'Keep Running' },
                      )
                    }
                  >
                    <XCircle className="h-3.5 w-3.5" /> Cancel
                  </button>
                )}
              </div>
            </div>

            <div className="mt-4 space-y-2">
              {wf.activities.map((a) => {
                const selectedVal = assignPick[a.id] ?? (a.assigneeId ? String(a.assigneeId) : '');
                const isSameAssignee =
                  !selectedVal || (a.assigneeId !== undefined && a.assigneeId !== null && Number(selectedVal) === a.assigneeId);

                return (
                  <div key={a.id} className="flex flex-wrap items-center justify-between gap-3 rounded-lg border border-gray-200 bg-gray-50 px-3 py-2 text-xs">
                    <div>
                      <span className="font-semibold text-gray-900">{a.runPosition}. {a.stepCode} — {a.activityName}</span>
                      <span className="ml-2 text-gray-500">({a.assigneeName || 'Unassigned'})</span>
                    </div>
                    <div className="flex flex-wrap items-center gap-2">
                      <span className={`badge ${getStatusBadgeClass(a.status)}`}>{a.status}</span>

                      {/* Assign / Reassign */}
                      {['UPCOMING', 'READY', 'IN_PROGRESS', 'PAUSED', 'CHANGES_REQUESTED'].includes(a.status) && (
                        <div className="flex items-center gap-1">
                          <select
                            className="input py-1 text-xs w-40"
                            value={selectedVal}
                            onChange={(e) => setAssignPick({ ...assignPick, [a.id]: e.target.value })}
                          >
                            <option value="">Assign...</option>
                            {(users?.items ?? []).filter((u) => u.isActive).map((u) => (
                              <option key={u.id} value={u.id}>{u.displayName}</option>
                            ))}
                          </select>
                          <button
                            className="btn-secondary py-1 px-2.5 text-xs"
                            disabled={isSameAssignee || assignMutation.isPending}
                            title={isSameAssignee ? 'Select a different employee to reassign' : 'Save assignment'}
                            onClick={() =>
                              assignMutation.mutate({
                                actId: a.id,
                                userId: Number(selectedVal),
                                reason: a.assigneeId ? 'Admin reassignment' : undefined,
                              })
                            }
                          >
                            {a.assigneeId ? 'Reassign' : 'Assign'}
                          </button>
                        </div>
                      )}

                      {/* Review Approve / Reject */}
                      {a.status === 'IN_REVIEW' && (
                        <div className="flex items-center gap-1">
                          <input
                            className="input py-1 text-xs w-40"
                            placeholder="Review remarks..."
                            value={remarks[a.id] || ''}
                            onChange={(e) => setRemarks({ ...remarks, [a.id]: e.target.value })}
                          />
                          <button
                            className="btn-primary py-1 px-2 text-xs"
                            disabled={reviewMutation.isPending}
                            onClick={() => reviewMutation.mutate({ actId: a.id, decision: 'APPROVED', note: remarks[a.id] || 'Approved' })}
                          >
                            Approve
                          </button>
                          <button
                            className="btn-secondary py-1 px-2 text-xs text-red-700"
                            disabled={reviewMutation.isPending}
                            onClick={() => reviewMutation.mutate({ actId: a.id, decision: 'REJECTED', note: remarks[a.id] || 'Changes required' })}
                          >
                            Reject
                          </button>
                        </div>
                      )}
                    </div>
                  </div>
                );
              })}
            </div>
          </div>
        ))}
        {(data?.items.length ?? 0) === 0 && (
          <div className="card p-8 text-center text-sm text-gray-500">No workflow instances started yet. Use the form above to start one!</div>
        )}
      </div>
    </div>
  );
};

export const MyActivitiesPage: React.FC = () => {
  const qc = useQueryClient();
  const { showAlert } = useAlert();
  const [note, setNote] = useState('');

  const { data } = useQuery<ActivityInstanceDto[]>({
    queryKey: ['my-activities'],
    queryFn: async () => (await api.get('/activity-instances/mine')).data,
  });

  const action = useMutation({
    mutationFn: ({ url, body }: { url: string; body?: unknown; msg?: string }) => api.post(url, body ?? {}),
    onSuccess: (_res, vars) => {
      setNote('');
      if (vars.msg) showAlert('success', 'Action Completed', vars.msg);
      qc.invalidateQueries({ queryKey: ['my-activities'] });
    },
  });

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900">My Assigned Activities</h1>
      <div className="space-y-4">
        {(data ?? []).map((a) => (
          <div key={a.id} className="card p-5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <div className="text-xs font-bold text-blue-600">{a.stepCode} • {a.activityType}</div>
                <div className="text-lg font-bold text-gray-900">{a.activityName}</div>
                <div className="text-xs text-gray-500">
                  Progress: {a.latestPercentDone}% • Open blockers: {a.openBlockerCount}
                  {a.activityType === 'STANDARD' && a.startedAt && a.dueAt && (
                    <span className="ml-2 font-mono font-medium text-gray-900">
                      • Window: {fmtTime(a.startedAt)} – {fmtTime(a.dueAt)}
                    </span>
                  )}
                </div>
              </div>
              <span className={`badge ${getStatusBadgeClass(a.status)}`}>{a.status}</span>
            </div>

            <div className="mt-4 flex flex-wrap items-center gap-2">
              {a.status === 'READY' && (
                <button className="btn-primary" disabled={action.isPending} onClick={() => action.mutate({ url: `/activity-instances/${a.id}/start`, msg: `"${a.activityName}" is now IN PROGRESS.` })}>
                  <Play className="h-4 w-4" /> Start Activity
                </button>
              )}
              {a.activityType === 'TIMER' && (a.status === 'IN_PROGRESS' || a.status === 'PAUSED' || a.status === 'CHANGES_REQUESTED') && (
                <InlineTimerControls activity={a} />
              )}
              {(a.status === 'IN_PROGRESS' || a.status === 'CHANGES_REQUESTED') && (
                <>
                  <input className="input max-w-xs" placeholder="Submission / blocker note..." value={note} onChange={(e) => setNote(e.target.value)} />
                  <button className="btn-primary" onClick={() => action.mutate({ url: `/activity-instances/${a.id}/reviews`, body: { submissionNote: note }, msg: 'Work submitted for admin review.' })}>
                    <Send className="h-4 w-4" /> Submit for Review
                  </button>
                  <button className="btn-secondary" onClick={() => action.mutate({ url: `/activity-instances/${a.id}/blockers`, body: { severity: 'HIGH', description: note || 'Blocked pending input' }, msg: 'Blocker reported.' })}>
                    <AlertTriangle className="h-4 w-4" /> Report Blocker
                  </button>
                </>
              )}
              {a.status === 'APPROVED' && (
                <button className="btn-primary" onClick={() => action.mutate({ url: `/activity-instances/${a.id}/confirm-completion`, msg: 'Completion confirmed! Next activity activated.' })}>
                  <CheckCircle2 className="h-4 w-4" /> Confirm Completion
                </button>
              )}
            </div>
          </div>
        ))}
        {(data?.length ?? 0) === 0 && (
          <div className="card p-8 text-center text-sm text-gray-500">No activities currently assigned to you.</div>
        )}
      </div>
    </div>
  );
};
