import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { UserCheck } from 'lucide-react';
import { api } from '../../services/api';
import { PagedResult, WorkflowInstanceDto } from '../../types';
import { getStatusBadgeClass } from '../../utils/format';
import { useAlert } from '../../components/modals/AlertModal';

export const AssignmentsPage: React.FC = () => {
  const qc = useQueryClient();
  const { showAlert } = useAlert();
  const [filter, setFilter] = useState<'ALL' | 'UNASSIGNED' | 'ASSIGNED'>('ALL');
  const [pick, setPick] = useState<Record<number, string>>({});

  const { data: runs } = useQuery<PagedResult<WorkflowInstanceDto>>({
    queryKey: ['workflow-instances'],
    queryFn: async () => (await api.get('/workflow-instances', { params: { pageSize: 100 } })).data,
  });

  const { data: users } = useQuery<PagedResult<{ id: number; displayName: string; isActive: boolean }>>({
    queryKey: ['users-select'],
    queryFn: async () => (await api.get('/users', { params: { pageSize: 100 } })).data,
  });

  const assignMutation = useMutation({
    mutationFn: ({ actId, userId, reason }: { actId: number; userId: number; reason?: string }) =>
      api.post(`/activity-instances/${actId}/assign`, { assigneeId: userId, reason }),
    onSuccess: (_res, vars) => {
      const emp = users?.items.find((u) => u.id === vars.userId);
      setPick((prev) => {
        const next = { ...prev };
        delete next[vars.actId];
        return next;
      });
      showAlert('success', vars.reason ? 'Reassigned' : 'Assigned', `Activity assigned to ${emp?.displayName ?? 'employee'}.`);
      qc.invalidateQueries({ queryKey: ['workflow-instances'] });
    },
  });

  const rows = (runs?.items ?? [])
    .flatMap((w) =>
      w.activities
        .filter((a) => !['COMPLETED', 'CANCELLED', 'FAILED'].includes(a.status))
        .map((a) => ({ ...a, businessRef: w.businessRef, workflowName: w.workflowName })),
    )
    .filter((r) => {
      if (filter === 'UNASSIGNED') return !r.assigneeId;
      if (filter === 'ASSIGNED') return !!r.assigneeId;
      return true;
    });

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-2xl font-bold text-gray-900">Activity Assignments</h1>
          <p className="text-sm text-gray-500">Assign or reassign active and upcoming activities across running workflows.</p>
        </div>
        <div className="flex gap-1 rounded-lg bg-gray-200/70 p-1 text-xs font-semibold">
          {(['ALL', 'UNASSIGNED', 'ASSIGNED'] as const).map((f) => (
            <button
              key={f}
              onClick={() => setFilter(f)}
              className={`rounded-md px-3 py-1.5 transition ${filter === f ? 'bg-white text-gray-900 shadow-sm' : 'text-gray-600'}`}
            >
              {f}
            </button>
          ))}
        </div>
      </div>

      <div className="card overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b bg-gray-50 text-xs uppercase text-gray-500">
            <tr>
              <th className="px-4 py-3">Business Ref</th>
              <th className="px-4 py-3">Step / Activity</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3">Current Owner</th>
              <th className="px-4 py-3">Assign / Transfer</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {rows.map((a) => {
              const selected = pick[a.id] ?? (a.assigneeId ? String(a.assigneeId) : '');
              const isSame = !selected || (a.assigneeId != null && Number(selected) === a.assigneeId);
              const locked = ['IN_REVIEW', 'APPROVED'].includes(a.status);

              return (
                <tr key={a.id} className="hover:bg-gray-50">
                  <td className="px-4 py-3 font-semibold text-gray-900">{a.businessRef}</td>
                  <td className="px-4 py-3">
                    <span className="font-mono text-xs text-blue-600">{a.stepCode}</span> {a.activityName}
                  </td>
                  <td className="px-4 py-3"><span className={`badge ${getStatusBadgeClass(a.status)}`}>{a.status}</span></td>
                  <td className="px-4 py-3 text-gray-700">{a.assigneeName || <span className="text-amber-600">Unassigned</span>}</td>
                  <td className="px-4 py-3">
                    {locked ? (
                      <span className="text-xs text-gray-400">Locked during review</span>
                    ) : (
                      <div className="flex items-center gap-1.5">
                        <select
                          className="input py-1 text-xs w-40"
                          value={selected}
                          onChange={(e) => setPick({ ...pick, [a.id]: e.target.value })}
                        >
                          <option value="">Select user...</option>
                          {(users?.items ?? []).filter((u) => u.isActive).map((u) => (
                            <option key={u.id} value={u.id}>{u.displayName}</option>
                          ))}
                        </select>
                        <button
                          className="btn-secondary py-1 px-2.5 text-xs"
                          disabled={isSame || assignMutation.isPending}
                          onClick={() =>
                            assignMutation.mutate({
                              actId: a.id,
                              userId: Number(selected),
                              reason: a.assigneeId ? 'Reassigned from Assignments console' : undefined,
                            })
                          }
                        >
                          <UserCheck className="h-3.5 w-3.5" /> {a.assigneeId ? 'Reassign' : 'Assign'}
                        </button>
                      </div>
                    )}
                  </td>
                </tr>
              );
            })}
            {rows.length === 0 && (
              <tr><td colSpan={5} className="px-4 py-8 text-center text-gray-500">No activities match this filter.</td></tr>
            )}
          </tbody>
        </table>
      </div>
    </div>
  );
};
