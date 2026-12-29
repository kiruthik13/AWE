import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { CheckCircle2, XCircle } from 'lucide-react';
import { api } from '../../services/api';
import { ActivityInstanceDto } from '../../types';
import { useAlert } from '../../components/modals/AlertModal';
import { StatusBadge } from '../../components/ui/StatusBadge';

export const ReviewsPage: React.FC = () => {
  const qc = useQueryClient();
  const { showAlert } = useAlert();
  const [remarks, setRemarks] = useState<Record<number, string>>({});

  const { data: pending, isLoading } = useQuery<ActivityInstanceDto[]>({
    queryKey: ['pending-reviews'],
    queryFn: async () => (await api.get('/activity-instances/pending-reviews')).data,
  });

  const decideMutation = useMutation({
    mutationFn: async ({ actId, decision, note }: { actId: number; decision: 'APPROVED' | 'REJECTED'; note?: string }) => {
      if (decision === 'REJECTED' && !note?.trim()) {
        throw new Error('REMARKS_REQUIRED');
      }
      const reviews = (await api.get(`/activity-instances/${actId}/reviews`)).data as { id: number; decision: string }[];
      const open = reviews.find((r) => r.decision === 'PENDING');
      if (!open) throw new Error('NO_PENDING');
      return api.post(`/activity-instances/${actId}/reviews/${open.id}/decision`, { decision, remarks: note?.trim() });
    },
    onSuccess: (_res, vars) => {
      showAlert(
        vars.decision === 'APPROVED' ? 'success' : 'warning',
        vars.decision === 'APPROVED' ? 'Review Approved' : 'Changes Requested',
        vars.decision === 'APPROVED'
          ? 'Approved! The employee must confirm completion to advance the workflow.'
          : 'Rejected and returned to the employee with your remarks.',
      );
      qc.invalidateQueries({ queryKey: ['pending-reviews'] });
      qc.invalidateQueries({ queryKey: ['workflow-instances'] });
    },
    onError: (err: unknown) => {
      if ((err as Error)?.message === 'REMARKS_REQUIRED') {
        showAlert('warning', 'Remarks Required', 'Please enter rejection remarks explaining what the employee must fix.');
      }
    },
  });

  if (isLoading) return <div className="p-8 text-sm text-gray-500">Loading review queue...</div>;

  return (
    <div className="space-y-6">
      <div>
        <h1 className="text-2xl font-bold text-gray-900">Pending Activity Reviews</h1>
        <p className="text-sm text-gray-500">Approve submitted work or reject with correction instructions.</p>
      </div>

      <div className="space-y-4">
        {(pending ?? []).map((a) => (
          <div key={a.id} className="card p-5">
            <div className="flex flex-wrap items-center justify-between gap-2">
              <div>
                <div className="text-xs font-bold text-blue-600">Workflow #{a.workflowInstanceId} • {a.stepCode} ({a.activityType})</div>
                <div className="text-lg font-bold text-gray-900">{a.activityName}</div>
                <div className="text-xs text-gray-500">Assigned to: <strong>{a.assigneeName || '—'}</strong> • Progress: {a.latestPercentDone}%</div>
              </div>
              <StatusBadge status={a.status} />
            </div>

            <div className="mt-4 flex flex-wrap items-center gap-2">
              <input
                className="input max-w-md"
                placeholder="Review comments / rejection reason (required for reject)..."
                value={remarks[a.id] || ''}
                onChange={(e) => setRemarks({ ...remarks, [a.id]: e.target.value })}
              />
              <button
                className="btn-primary"
                disabled={decideMutation.isPending}
                onClick={() => decideMutation.mutate({ actId: a.id, decision: 'APPROVED', note: remarks[a.id] || 'Approved' })}
              >
                <CheckCircle2 className="h-4 w-4" /> Approve
              </button>
              <button
                className="btn-secondary text-red-700 hover:bg-red-50"
                disabled={decideMutation.isPending}
                onClick={() => decideMutation.mutate({ actId: a.id, decision: 'REJECTED', note: remarks[a.id] })}
              >
                <XCircle className="h-4 w-4" /> Reject
              </button>
            </div>
          </div>
        ))}
        {(pending?.length ?? 0) === 0 && (
          <div className="card p-8 text-center text-sm text-gray-500">No activities are currently waiting for review.</div>
        )}
      </div>
    </div>
  );
};
