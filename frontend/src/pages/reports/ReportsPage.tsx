import React from 'react';
import { useQuery } from '@tanstack/react-query';
import { Download, BarChart3, CheckCircle2, AlertTriangle, Clock } from 'lucide-react';
import { api } from '../../services/api';
import { PagedResult, WorkflowInstanceDto } from '../../types';
import { getStatusBadgeClass } from '../../utils/format';

export const ReportsPage: React.FC = () => {
  const { data: runs, isLoading } = useQuery<PagedResult<WorkflowInstanceDto>>({
    queryKey: ['report-runs'],
    queryFn: async () => (await api.get('/workflow-instances', { params: { pageSize: 100 } })).data,
  });

  const { data: escalations } = useQuery<{ id: number; escalationLevel: number; responses: { responseType: string }[] }[]>({
    queryKey: ['report-escalations'],
    queryFn: async () => (await api.get('/escalations/logs')).data,
  });

  const items = runs?.items ?? [];
  const totalRuns = items.length;
  const completedRuns = items.filter((w) => w.status === 'COMPLETED').length;
  const runningRuns = items.filter((w) => w.status === 'RUNNING').length;
  const cancelledRuns = items.filter((w) => w.status === 'CANCELLED').length;
  const allActs = items.flatMap((w) => w.activities);
  const completedActs = allActs.filter((a) => a.status === 'COMPLETED').length;
  const overdueActs = allActs.filter(
    (a) => a.dueAt && new Date(a.dueAt).getTime() < Date.now() && !a.resolvedAt && ['IN_PROGRESS', 'CHANGES_REQUESTED'].includes(a.status),
  ).length;
  const completionRate = totalRuns === 0 ? 0 : Math.round((completedRuns / totalRuns) * 100);
  const openEsc = (escalations ?? []).filter((e) => !e.responses.some((r) => r.responseType === 'RESOLVED')).length;

  const exportCsv = () => {
    const header = ['WorkflowId', 'BusinessRef', 'Workflow', 'Version', 'Status', 'Progress%', 'StartedAt', 'EndedAt'];
    const rows = items.map((w) => [
      w.id,
      `"${w.businessRef}"`,
      `"${w.workflowName}"`,
      w.workflowVersion,
      w.status,
      w.progressPercent,
      w.startedAt,
      w.endedAt ?? '',
    ]);
    const csv = [header.join(','), ...rows.map((r) => r.join(','))].join('\n');
    const blob = new Blob([csv], { type: 'text/csv;charset=utf-8;' });
    const url = URL.createObjectURL(blob);
    const a = document.createElement('a');
    a.href = url;
    a.download = `awe-workflow-report-${new Date().toISOString().slice(0, 10)}.csv`;
    a.click();
    URL.revokeObjectURL(url);
  };

  if (isLoading) return <div className="p-8 text-sm text-gray-500">Generating report from live database...</div>;

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Reports & Analytics</h1>
          <p className="text-sm text-gray-500">Live workflow completion, SLA health, and escalation summary from PostgreSQL.</p>
        </div>
        <button className="btn-primary" onClick={exportCsv} disabled={items.length === 0}>
          <Download className="h-4 w-4" /> Export CSV
        </button>
      </div>

      {/* KPI Row */}
      <div className="grid gap-4 sm:grid-cols-2 lg:grid-cols-4">
        <div className="card p-5">
          <div className="flex items-center justify-between text-xs font-semibold uppercase text-gray-500">
            Completion Rate <BarChart3 className="h-4 w-4 text-blue-600" />
          </div>
          <div className="mt-2 text-3xl font-bold text-gray-900">{completionRate}%</div>
          <div className="mt-1 text-xs text-gray-500">{completedRuns} of {totalRuns} workflows completed</div>
        </div>
        <div className="card p-5">
          <div className="flex items-center justify-between text-xs font-semibold uppercase text-gray-500">
            Activities Done <CheckCircle2 className="h-4 w-4 text-emerald-600" />
          </div>
          <div className="mt-2 text-3xl font-bold text-gray-900">{completedActs}</div>
          <div className="mt-1 text-xs text-gray-500">of {allActs.length} total activities</div>
        </div>
        <div className="card p-5">
          <div className="flex items-center justify-between text-xs font-semibold uppercase text-gray-500">
            Overdue SLA <Clock className="h-4 w-4 text-amber-600" />
          </div>
          <div className="mt-2 text-3xl font-bold text-amber-700">{overdueActs}</div>
          <div className="mt-1 text-xs text-gray-500">currently past deadline</div>
        </div>
        <div className="card p-5">
          <div className="flex items-center justify-between text-xs font-semibold uppercase text-gray-500">
            Open Escalations <AlertTriangle className="h-4 w-4 text-rose-600" />
          </div>
          <div className="mt-2 text-3xl font-bold text-rose-700">{openEsc}</div>
          <div className="mt-1 text-xs text-gray-500">{(escalations ?? []).length} total logged</div>
        </div>
      </div>

      {/* Status distribution bar */}
      <div className="card p-5">
        <h2 className="mb-3 text-sm font-semibold text-gray-900">Workflow Status Distribution</h2>
        <div className="grid gap-3 sm:grid-cols-3">
          {[
            { label: 'RUNNING', count: runningRuns, color: 'bg-blue-600' },
            { label: 'COMPLETED', count: completedRuns, color: 'bg-emerald-600' },
            { label: 'CANCELLED', count: cancelledRuns, color: 'bg-red-500' },
          ].map((s) => {
            const pct = totalRuns === 0 ? 0 : Math.round((s.count / totalRuns) * 100);
            return (
              <div key={s.label} className="space-y-1">
                <div className="flex justify-between text-xs font-medium text-gray-700">
                  <span>{s.label}</span>
                  <span>{s.count} ({pct}%)</span>
                </div>
                <div className="h-2.5 w-full rounded-full bg-gray-100">
                  <div className={`h-2.5 rounded-full ${s.color}`} style={{ width: `${pct}%` }} />
                </div>
              </div>
            );
          })}
        </div>
      </div>

      {/* Detailed Execution Table */}
      <div className="card overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b bg-gray-50 text-xs uppercase text-gray-500">
            <tr>
              <th className="px-4 py-3">Business Ref</th>
              <th className="px-4 py-3">Workflow</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3">Progress</th>
              <th className="px-4 py-3">Steps Done</th>
              <th className="px-4 py-3">Started</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {items.map((w) => (
              <tr key={w.id} className="hover:bg-gray-50">
                <td className="px-4 py-3 font-semibold text-gray-900">{w.businessRef}</td>
                <td className="px-4 py-3 text-gray-600">{w.workflowName} v{w.workflowVersion}</td>
                <td className="px-4 py-3"><span className={`badge ${getStatusBadgeClass(w.status)}`}>{w.status}</span></td>
                <td className="px-4 py-3 font-semibold text-blue-600">{w.progressPercent}%</td>
                <td className="px-4 py-3 text-gray-600">{w.activities.filter((a) => a.status === 'COMPLETED').length} / {w.activities.length}</td>
                <td className="px-4 py-3 text-xs text-gray-500">{new Date(w.startedAt).toLocaleString()}</td>
              </tr>
            ))}
            {items.length === 0 && (
              <tr><td colSpan={6} className="px-4 py-8 text-center text-gray-500">No workflow executions to report yet.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
};
