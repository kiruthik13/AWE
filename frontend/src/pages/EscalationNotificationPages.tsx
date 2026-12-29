import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Check, CheckCircle2 } from 'lucide-react';
import { api } from '../services/api';
import { PagedResult } from '../types';
import { useAlert } from '../components/modals/AlertModal';

export const EscalationsPage: React.FC = () => {
  const qc = useQueryClient();
  const { showAlert } = useAlert();
  const [unresolvedOnly, setUnresolvedOnly] = useState(false);

  const { data } = useQuery<{ id: number; activityInstanceId: number; escalationLevel: number; triggeredAt: string; responseDueAt: string; responses: { id: number; responseType: string; responderName: string }[] }[]>({
    queryKey: ['escalation-logs', unresolvedOnly],
    queryFn: async () => (await api.get('/escalations/logs', { params: { unresolvedOnly } })).data,
  });

  const respond = useMutation({
    mutationFn: ({ id, responseType }: { id: number; responseType: string }) =>
      api.post(`/escalations/logs/${id}/respond`, { responseType, remarks: `${responseType} via dashboard` }),
    onSuccess: (_res, vars) => {
      showAlert('success', `Escalation ${vars.responseType}`, 'Your response has been recorded in the escalation log.');
      qc.invalidateQueries({ queryKey: ['escalation-logs'] });
    },
  });

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Escalation Monitoring</h1>
          <p className="text-sm text-gray-500">Dynamic multi-level escalation events (acknowledgement records receipt; only RESOLVED closes alerts).</p>
        </div>
        <label className="flex items-center gap-2 text-xs font-medium text-gray-700">
          <input type="checkbox" checked={unresolvedOnly} onChange={(e) => setUnresolvedOnly(e.target.checked)} />
          Unresolved only
        </label>
      </div>
      <div className="card overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b bg-gray-50 text-xs uppercase text-gray-500">
            <tr><th className="px-4 py-3">Activity #</th><th className="px-4 py-3">Level</th><th className="px-4 py-3">Triggered</th><th className="px-4 py-3">Response Due</th><th className="px-4 py-3">Responses</th><th className="px-4 py-3">Actions</th></tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {(data ?? []).map((e) => (
              <tr key={e.id}>
                <td className="px-4 py-3 font-mono">#{e.activityInstanceId}</td>
                <td className="px-4 py-3"><span className="badge bg-[#fdeff2] text-[#9f1239] ring-1 ring-inset ring-[#f6cdd7]">Level {e.escalationLevel}</span></td>
                <td className="px-4 py-3 text-xs text-gray-600">{new Date(e.triggeredAt).toLocaleString()}</td>
                <td className="px-4 py-3 text-xs text-gray-600">{new Date(e.responseDueAt).toLocaleString()}</td>
                <td className="px-4 py-3 space-x-1">
                  {e.responses.map((r) => <span key={r.id} className="badge bg-gray-100 text-gray-700">{r.responseType}</span>)}
                </td>
                <td className="px-4 py-3 flex gap-2">
                  <button className="btn-secondary py-1 text-xs" onClick={() => respond.mutate({ id: e.id, responseType: 'ACKNOWLEDGED' })}>Acknowledge</button>
                  <button className="btn-primary py-1 text-xs" onClick={() => respond.mutate({ id: e.id, responseType: 'RESOLVED' })}><CheckCircle2 className="h-3.5 w-3.5" /> Resolve</button>
                </td>
              </tr>
            ))}
            {(data?.length ?? 0) === 0 && (
              <tr><td colSpan={6} className="px-4 py-8 text-center text-gray-500">No escalation events recorded.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
};

export const NotificationsPage: React.FC = () => {
  const qc = useQueryClient();
  const { showAlert } = useAlert();
  const { data } = useQuery<{ id: number; channel: string; subject?: string; body: string; status: string; readAt?: string; createdAt: string }[]>({
    queryKey: ['inbox'],
    queryFn: async () => (await api.get('/notifications/inbox')).data,
  });

  const markRead = useMutation({
    mutationFn: (id: number) => api.post(`/notifications/${id}/read`),
    onSuccess: () => {
      showAlert('info', 'Marked as Read', 'Notification marked as read.');
      qc.invalidateQueries({ queryKey: ['inbox'] });
    },
  });

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900">Notification Center</h1>
      <div className="space-y-3">
        {(data ?? []).map((n) => (
          <div key={n.id} className={`card flex items-start justify-between gap-4 p-4 ${!n.readAt ? 'border-l-4 border-l-blue-600' : ''}`}>
            <div>
              <div className="flex items-center gap-2">
                <span className="font-semibold text-gray-900">{n.subject || 'Notification'}</span>
                <span className="badge bg-gray-100 text-gray-600">{n.channel}</span>
                <span className="badge bg-blue-50 text-blue-600">{n.status}</span>
              </div>
              <p className="mt-1 text-sm text-gray-600">{n.body}</p>
              <div className="mt-1 text-[11px] text-gray-400">{new Date(n.createdAt).toLocaleString()}</div>
            </div>
            {n.channel === 'IN_APP' && !n.readAt && (
              <button className="btn-secondary shrink-0 py-1 text-xs" onClick={() => markRead.mutate(n.id)}>
                <Check className="h-3.5 w-3.5" /> Mark Read
              </button>
            )}
          </div>
        ))}
        {(data?.length ?? 0) === 0 && (
          <div className="card p-8 text-center text-sm text-gray-500">Your inbox is empty.</div>
        )}
      </div>
    </div>
  );
};

export const AuditReportsPage: React.FC = () => {
  const [search, setSearch] = useState('');
  const [tableFilter, setTableFilter] = useState('');

  const { data } = useQuery<PagedResult<{ id: number; tableName: string; recordId: number; actionType: string; eventType: string; reason?: string; performedAt: string }>>({
    queryKey: ['audit-logs', search, tableFilter],
    queryFn: async () => (await api.get('/audit-logs', { params: { search: search || undefined, tableName: tableFilter || undefined, pageSize: 100 } })).data,
  });

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Audit Reports</h1>
          <p className="text-sm text-gray-500">Append-only business & assignment history from PostgreSQL (`audit_logs`).</p>
        </div>
        <div className="flex gap-2">
          <select className="input text-xs w-48" value={tableFilter} onChange={(e) => setTableFilter(e.target.value)}>
            <option value="">All Categories</option>
            <option value="activity_defs">Activity Templates</option>
            <option value="activity_instances">Activity Tasks</option>
            <option value="activity_reviews">Reviews</option>
            <option value="workflow_defs">Workflow Definitions</option>
            <option value="workflow_instances">Workflow Runs</option>
            <option value="sequence_changes">Sequence Changes</option>
            <option value="escalation_responses">Escalation Responses</option>
            <option value="users">Users</option>
            <option value="roles">Roles</option>
            <option value="user_roles">Role Assignments</option>
          </select>
          <input className="input text-xs w-48" placeholder="Search event / reason..." value={search} onChange={(e) => setSearch(e.target.value)} />
        </div>
      </div>
      <div className="card overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b bg-gray-50 text-xs uppercase text-gray-500">
            <tr><th className="px-4 py-3">Time</th><th className="px-4 py-3">Table</th><th className="px-4 py-3">Record</th><th className="px-4 py-3">Action</th><th className="px-4 py-3">Event</th><th className="px-4 py-3">Reason</th></tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {(data?.items ?? []).map((a) => (
              <tr key={a.id}>
                <td className="px-4 py-3 text-xs text-gray-600">{new Date(a.performedAt).toLocaleString()}</td>
                <td className="px-4 py-3 font-mono text-xs">{a.tableName}</td>
                <td className="px-4 py-3 font-mono text-xs">#{a.recordId}</td>
                <td className="px-4 py-3"><span className="badge bg-gray-100 text-gray-700">{a.actionType}</span></td>
                <td className="px-4 py-3 font-medium text-gray-900">{a.eventType}</td>
                <td className="px-4 py-3 text-gray-600">{a.reason || '—'}</td>
              </tr>
            ))}
            {(data?.items.length ?? 0) === 0 && (
              <tr><td colSpan={6} className="px-4 py-8 text-center text-gray-500">No audit records match your filter.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
};
