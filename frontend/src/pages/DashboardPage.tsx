import React, { useEffect, useState } from 'react';
import { useQuery } from '@tanstack/react-query';
import { useNavigate } from 'react-router-dom';
import { Plus, ArrowRight, PlayCircle, CheckCircle2, Clock, ListTodo } from 'lucide-react';

const CountUp: React.FC<{ value: number; duration?: number }> = ({ value, duration = 450 }) => {
  const [display, setDisplay] = useState(0);

  useEffect(() => {
    if (window.matchMedia('(prefers-reduced-motion: reduce)').matches) {
      setDisplay(value);
      return;
    }
    let frameId = 0;
    const start = performance.now();
    const tick = (now: number) => {
      const progress = Math.min(1, (now - start) / duration);
      const eased = 1 - Math.pow(1 - progress, 3);
      setDisplay(Math.round(value * eased));
      if (progress < 1) frameId = requestAnimationFrame(tick);
    };
    frameId = requestAnimationFrame(tick);
    return () => cancelAnimationFrame(frameId);
  }, [value, duration]);

  return <>{display}</>;
};
import { api } from '../services/api';
import { DashboardSummary, PagedResult, WorkflowInstanceDto } from '../types';
import { useAuth } from '../hooks/useAuth';
import { getStatusBadgeClass } from '../utils/format';

interface AuditRow {
  id: number;
  tableName: string;
  recordId: number;
  actionType: string;
  eventType: string;
  reason?: string;
  performedAt: string;
}

interface InboxRow {
  id: number;
  subject?: string;
  body: string;
  channel: string;
  readAt?: string;
  createdAt: string;
}

function formatAuditTitle(eventType: string, actionType: string): string {
  switch (eventType) {
    case 'REASSIGNMENT': return 'Activity reassigned';
    case 'ASSIGNMENT': return 'Activity assigned';
    case 'STATUS_CHANGE': return 'Status updated';
    case 'WORKFLOW_CHANGE':
      return actionType === 'INSERT' ? 'Workflow created' : actionType === 'DELETE' ? 'Workflow deleted' : 'Workflow updated';
    case 'ROLE_CHANGE':
      return actionType === 'INSERT' ? 'Role assigned' : actionType === 'DELETE' ? 'Role removed' : 'Role updated';
    case 'REVIEW_DECISION': return 'Review decision recorded';
    case 'ESCALATION_ACTION': return 'Escalation updated';
    case 'SEQUENCE_CHANGE': return 'Sequence reordered';
    case 'CANCELLATION': return 'Workflow cancelled';
    case 'CONFIG_CHANGE':
      return actionType === 'INSERT' ? 'Configuration created' : actionType === 'DELETE' ? 'Configuration deleted' : 'Configuration updated';
    default:
      return eventType.replace(/_/g, ' ').toLowerCase().replace(/^\w/, (c) => c.toUpperCase());
  }
}

function formatAuditTarget(tableName: string, recordId: number, reason?: string): string {
  if (reason && reason.trim()) return reason.trim();
  const labels: Record<string, string> = {
    tenants: 'Company profile',
    users: 'User account',
    roles: 'Role definition',
    user_roles: 'User role mapping',
    projects: 'Business module',
    activity_defs: 'Activity template',
    activity_instances: 'Activity task',
    activity_updates: 'Progress / blocker update',
    activity_reviews: 'Submission review',
    activity_attachments: 'Attachment',
    workflow_defs: 'Workflow definition',
    workflow_steps: 'Workflow step',
    workflow_instances: 'Workflow run',
    sequence_changes: 'Upcoming sequence',
    timer_sessions: 'Timer session',
    escalation_rules: 'Escalation rule',
    escalation_logs: 'Escalation event',
    escalation_responses: 'Escalation response',
    notification_templates: 'Notification template',
    notifications: 'Notification',
  };
  return `${labels[tableName] ?? 'Record'} #${recordId}`;
}

function relativeTime(iso: string): string {
  const diffSec = Math.max(0, Math.floor((Date.now() - new Date(iso).getTime()) / 1000));
  if (diffSec < 60) return 'just now';
  if (diffSec < 3600) return `${Math.floor(diffSec / 60)}m ago`;
  if (diffSec < 86400) return `${Math.floor(diffSec / 3600)}h ago`;
  return new Date(iso).toLocaleDateString();
}

export const DashboardPage: React.FC = () => {
  const { isAdmin, user } = useAuth();
  const navigate = useNavigate();
  const endpoint = isAdmin ? '/dashboards/admin' : '/dashboards/employee';

  const { data, isLoading, isError } = useQuery<DashboardSummary>({
    queryKey: ['dashboard', endpoint],
    queryFn: async () => (await api.get(endpoint)).data,
  });

  const { data: runs } = useQuery<PagedResult<WorkflowInstanceDto>>({
    queryKey: ['dashboard-runs'],
    queryFn: async () => (await api.get('/workflow-instances', { params: { pageSize: 6 } })).data,
  });

  const { data: auditLogs } = useQuery<PagedResult<AuditRow>>({
    queryKey: ['dashboard-audit'],
    queryFn: async () => (await api.get('/audit-logs', { params: { pageSize: 6 } })).data,
    enabled: isAdmin,
  });

  const { data: inbox } = useQuery<InboxRow[]>({
    queryKey: ['dashboard-inbox'],
    queryFn: async () => (await api.get('/notifications/inbox')).data,
    enabled: !isAdmin,
  });

  if (isLoading) {
    return (
      <div className="space-y-5">
        <div className="h-8 w-40 animate-pulse rounded bg-gray-200" />
        <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
          {[...Array(4)].map((_, i) => (
            <div key={i} className="h-24 animate-pulse rounded-lg border border-gray-200 bg-white" />
          ))}
        </div>
        <div className="h-64 animate-pulse rounded-lg border border-gray-200 bg-white" />
      </div>
    );
  }

  if (isError || !data) {
    return (
      <div className="rounded-lg border border-red-200 bg-red-50 p-4 text-sm text-red-700">
        Unable to load dashboard metrics. Ensure the AWE API and PostgreSQL are running.
      </div>
    );
  }

  const primaryStats = [
    ...(isAdmin
      ? [
          {
            label: 'Active workflows',
            value: data.activeWorkflows,
            to: '/workflows',
            tag: 'Running',
            icon: PlayCircle,
            cardHover: 'hover:border-blue-300/90 hover:shadow-[0_8px_24px_-8px_rgba(37,99,235,0.18)]',
            iconClass: 'bg-blue-600 text-white shadow-[0_6px_14px_-4px_rgba(37,99,235,0.5)]',
            tagClass: 'bg-blue-50 text-blue-700',
            barClass: 'bg-blue-600',
          },
        ]
      : []),
    {
      label: 'Completed workflows',
      value: data.completedWorkflows,
      to: isAdmin ? '/reports' : '/my-activities',
      tag: 'Done',
      icon: CheckCircle2,
      cardHover: 'hover:border-emerald-300/90 hover:shadow-[0_8px_24px_-8px_rgba(5,150,105,0.18)]',
      iconClass: 'bg-emerald-600 text-white shadow-[0_6px_14px_-4px_rgba(5,150,105,0.5)]',
      tagClass: 'bg-emerald-50 text-emerald-700',
      barClass: 'bg-emerald-600',
    },
    {
      label: 'Pending activities',
      value: data.pendingActivities,
      to: isAdmin ? '/assignments' : '/my-activities',
      tag: 'Queue',
      icon: ListTodo,
      cardHover: 'hover:border-amber-300/90 hover:shadow-[0_8px_24px_-8px_rgba(217,119,6,0.18)]',
      iconClass: 'bg-amber-500 text-white shadow-[0_6px_14px_-4px_rgba(217,119,6,0.5)]',
      tagClass: 'bg-amber-50 text-amber-700',
      barClass: 'bg-amber-500',
    },
    {
      label: 'In progress',
      value: data.inProgressActivities,
      to: isAdmin ? '/workflows' : '/my-activities',
      tag: 'Active',
      icon: Clock,
      cardHover: 'hover:border-sky-300/90 hover:shadow-[0_8px_24px_-8px_rgba(2,132,199,0.18)]',
      iconClass: 'bg-sky-600 text-white shadow-[0_6px_14px_-4px_rgba(2,132,199,0.5)]',
      tagClass: 'bg-sky-50 text-sky-700',
      barClass: 'bg-sky-600',
    },
  ];

  const operationalMetrics = [
    { label: 'Overdue SLA', value: data.overdueActivities, alert: data.overdueActivities > 0, to: isAdmin ? '/escalations' : '/my-activities' },
    { label: 'Running timers', value: data.runningTimers, alert: false, to: '/timers' },
    { label: 'Pending reviews', value: data.reviewRequests, alert: false, to: isAdmin ? '/reviews' : '/my-activities' },
    ...(isAdmin ? [{ label: 'Open escalations', value: data.openEscalations, alert: data.openEscalations > 0, to: '/escalations' }] : []),
    { label: 'Unread alerts', value: data.unreadNotifications, alert: false, to: '/notifications' },
  ];

  const recentRuns = runs?.items ?? [];
  const totalActs = recentRuns.reduce((sum, w) => sum + w.activities.length, 0);
  const doneActs = recentRuns.reduce((sum, w) => sum + w.activities.filter((a) => a.status === 'COMPLETED').length, 0);

  return (
    <div className="page-fade space-y-6">
      {/* Clean Page Header */}
      <div className="flex flex-wrap items-center justify-between gap-4">
        <div>
          <h1 className="text-[22px] font-semibold tracking-tight text-gray-900">Dashboard</h1>
          <p className="mt-0.5 text-[13px] text-gray-500">
            {user?.displayName} · {user?.tenantCode}
          </p>
        </div>

        <div className="flex items-center gap-2">
          {isAdmin ? (
            <>
              <button onClick={() => navigate('/workflow-designer')} className="btn-secondary">
                Designer
              </button>
              <button onClick={() => navigate('/workflows')} className="btn-primary">
                <Plus className="h-3.5 w-3.5" />
                Start workflow
              </button>
            </>
          ) : (
            <button onClick={() => navigate('/my-activities')} className="btn-primary">
              My activities
            </button>
          )}
        </div>
      </div>

      {/* Primary KPI Row — Clean white cards with solid semantic icon badges */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        {primaryStats.map(({ label, value, to, tag, icon: Icon, cardHover, iconClass, tagClass, barClass }, i) => (
          <button
            key={label}
            onClick={() => navigate(to)}
            className={`group animate-rise relative overflow-hidden rounded-xl border border-gray-200/90 bg-white p-5 text-left shadow-[0_1px_2px_rgba(16,24,40,0.04)] transition-all duration-200 ease-out hover:-translate-y-0.5 active:translate-y-0 ${cardHover}`}
            style={{ animationDelay: `${i * 55}ms` }}
          >
            <div className="flex items-center justify-between">
              <div className={`flex h-10 w-10 items-center justify-center rounded-xl transition-transform duration-200 group-hover:scale-105 ${iconClass}`}>
                <Icon className="h-5 w-5 stroke-[1.9]" />
              </div>
              <span className={`rounded-full px-2.5 py-0.5 text-[11px] font-medium ${tagClass}`}>
                {tag}
              </span>
            </div>

            <div className="stat-value mt-4 text-[32px] font-semibold tracking-tight text-gray-900">
              <CountUp value={value} />
            </div>

            <div className="mt-1 flex items-center justify-between">
              <span className="text-[13px] font-medium text-gray-500">{label}</span>
              <ArrowRight className="h-3.5 w-3.5 text-gray-300 transition-all duration-150 group-hover:translate-x-0.5 group-hover:text-gray-600" />
            </div>

            <div className={`animate-bar absolute bottom-0 left-0 h-[3px] w-full ${barClass} opacity-80`} style={{ animationDelay: `${120 + i * 55}ms` }} />
          </button>
        ))}
      </div>

      {/* Operational Counters Strip */}
      <div
        className="card animate-rise grid divide-y divide-gray-200 sm:grid-cols-2 sm:divide-x sm:divide-y-0 lg:grid-cols-5"
        style={{ animationDelay: '220ms' }}
      >
        {operationalMetrics.map((m) => (
          <button
            key={m.label}
            onClick={() => navigate(m.to)}
            className="group flex items-center justify-between px-5 py-3.5 text-left transition-colors duration-150 hover:bg-gray-50"
          >
            <span className="flex items-center gap-2 text-[12.5px] text-gray-600 transition-colors group-hover:text-gray-900">
              {m.alert && (
                <span className="relative flex h-2 w-2">
                  <span className="absolute inline-flex h-full w-full animate-ping rounded-full bg-red-400 opacity-75" />
                  <span className="relative inline-flex h-2 w-2 rounded-full bg-red-500" />
                </span>
              )}
              {m.label}
            </span>
            <span
              className={`stat-value text-[15px] font-semibold ${
                m.alert ? 'text-red-600' : 'text-gray-900'
              }`}
            >
              <CountUp value={m.value} duration={400} />
            </span>
          </button>
        ))}
      </div>

      {/* Main Content Split */}
      <div className="grid gap-6 lg:grid-cols-3">
        {/* Recent Workflow Runs Table */}
        <div
          className="card animate-rise overflow-hidden lg:col-span-2"
          style={{ animationDelay: '290ms' }}
        >
          <div className="flex items-center justify-between border-b border-gray-200 px-5 py-3.5">
            <div>
              <h2 className="text-[14px] font-semibold text-gray-900">Recent workflow runs</h2>
              <p className="text-xs text-gray-500">
                {doneActs} of {totalActs} steps completed across latest runs
              </p>
            </div>
            <button
              onClick={() => navigate(isAdmin ? '/workflows' : '/my-activities')}
              className="group inline-flex items-center gap-1 text-xs font-medium text-blue-600 transition-colors hover:text-blue-700"
            >
              View all
              <ArrowRight className="h-3 w-3 transition-transform duration-150 group-hover:translate-x-0.5" />
            </button>
          </div>

          {recentRuns.length > 0 ? (
            <div className="overflow-x-auto">
              <table className="w-full text-left">
                <thead>
                  <tr>
                    <th>Reference</th>
                    <th>Workflow</th>
                    <th>Status</th>
                    <th className="w-40">Progress</th>
                  </tr>
                </thead>
                <tbody>
                  {recentRuns.map((wf, i) => {
                    const current = wf.activities.find((a) =>
                      ['READY', 'IN_PROGRESS', 'IN_REVIEW', 'PAUSED', 'CHANGES_REQUESTED', 'APPROVED'].includes(
                        a.status,
                      ),
                    );
                    return (
                      <tr
                        key={wf.id}
                        onClick={() => navigate(isAdmin ? '/workflows' : '/my-activities')}
                        className="cursor-pointer"
                      >
                        <td className="font-mono text-xs font-medium text-gray-900">
                          {wf.businessRef}
                        </td>
                        <td>
                          <div className="text-[13px] font-medium text-gray-800">
                            {wf.workflowName}{' '}
                            <span className="text-gray-400">v{wf.workflowVersion}</span>
                          </div>
                          {current && (
                            <div className="text-[11.5px] text-gray-500">
                              {current.stepCode} · {current.activityName}
                            </div>
                          )}
                        </td>
                        <td>
                          <span className={`badge ${getStatusBadgeClass(wf.status)}`}>
                            {wf.status.replace(/_/g, ' ')}
                          </span>
                        </td>
                        <td>
                          <div className="flex items-center gap-2.5">
                            <div className="h-1.5 flex-1 overflow-hidden rounded-full bg-gray-100">
                              <div
                                className={`animate-bar h-full rounded-full ${
                                  wf.progressPercent === 100 ? 'bg-emerald-600' : 'bg-blue-600'
                                }`}
                                style={{
                                  width: `${wf.progressPercent}%`,
                                  animationDelay: `${340 + i * 60}ms`,
                                }}
                              />
                            </div>
                            <span className="w-8 text-right font-mono text-[11px] text-gray-600">
                              {wf.progressPercent}%
                            </span>
                          </div>
                        </td>
                      </tr>
                    );
                  })}
                </tbody>
              </table>
            </div>
          ) : (
            <div className="px-5 py-12 text-center text-[13px] text-gray-500">
              No workflow runs yet. Start one from the button above.
            </div>
          )}
        </div>

        {/* Right Column: Audit / Notifications */}
        <div
          className="card animate-rise overflow-hidden"
          style={{ animationDelay: '350ms' }}
        >
          <div className="flex items-center justify-between border-b border-gray-200 px-5 py-3.5">
            <h2 className="text-[14px] font-semibold text-gray-900">
              {isAdmin ? 'Audit log' : 'Notifications'}
            </h2>
            <button
              onClick={() => navigate(isAdmin ? '/audit' : '/notifications')}
              className="text-xs font-medium text-blue-600 hover:text-blue-700"
            >
              View all
            </button>
          </div>

          <div className="divide-y divide-gray-100">
            {isAdmin ? (
              (auditLogs?.items ?? []).length > 0 ? (
                (auditLogs?.items ?? []).map((log) => (
                  <div key={log.id} className="px-5 py-3">
                    <div className="flex items-baseline justify-between gap-2">
                      <span className="truncate text-[13px] font-medium text-gray-900">
                        {formatAuditTitle(log.eventType, log.actionType)}
                      </span>
                      <span className="shrink-0 text-[11px] text-gray-400">
                        {relativeTime(log.performedAt)}
                      </span>
                    </div>
                    <div className="mt-0.5 truncate text-xs text-gray-500">
                      {formatAuditTarget(log.tableName, log.recordId, log.reason)}
                    </div>
                  </div>
                ))
              ) : (
                <div className="px-5 py-10 text-center text-xs text-gray-500">
                  No audit events yet.
                </div>
              )
            ) : (inbox ?? []).slice(0, 6).length > 0 ? (
              (inbox ?? []).slice(0, 6).map((n) => (
                <div key={n.id} className="px-5 py-3">
                  <div className="flex items-baseline justify-between gap-2">
                    <span className="truncate text-[13px] font-medium text-gray-900">
                      {n.subject || 'Alert'}
                    </span>
                    <span className="shrink-0 text-[11px] text-gray-400">
                      {relativeTime(n.createdAt)}
                    </span>
                  </div>
                  <div className="mt-0.5 truncate text-xs text-gray-500">{n.body}</div>
                </div>
              ))
            ) : (
              <div className="px-5 py-10 text-center text-xs text-gray-500">
                No notifications yet.
              </div>
            )}
          </div>
        </div>
      </div>
    </div>
  );
};
