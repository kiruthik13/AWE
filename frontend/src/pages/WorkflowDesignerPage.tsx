import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { ArrowDown, ArrowUp, CopyPlus, Pencil, Plus, Rocket, Trash2, X } from 'lucide-react';
import { api } from '../services/api';
import { PagedResult, WorkflowDefDto } from '../types';
import { useAlert } from '../components/modals/AlertModal';

interface ActivityRow {
  id: number;
  moduleId: number;
  code: string;
  version: number;
  name: string;
  description?: string;
  moduleName: string;
  activityType: 'STANDARD' | 'TIMER';
  slaDurationMinutes?: number;
  timerDurationMinutes?: number;
  allowPause: boolean;
  isActive: boolean;
}

function calcWindowMinutes(from: string, to: string): number | null {
  if (!from || !to) return null;
  const [fh, fm] = from.split(':').map(Number);
  const [th, tm] = to.split(':').map(Number);
  if ([fh, fm, th, tm].some((n) => Number.isNaN(n))) return null;
  const diff = th * 60 + tm - (fh * 60 + fm);
  return diff > 0 ? diff : null;
}

function isWindowInvalid(from?: string, to?: string): boolean {
  if (!from || !to) return false;
  return calcWindowMinutes(from, to) === null;
}

function formatDurationLabel(mins: number): string {
  if (mins < 60) return `${mins}m`;
  const h = Math.floor(mins / 60);
  const m = mins % 60;
  return m === 0 ? `${h}h (${mins}m)` : `${h}h ${m}m (${mins}m)`;
}

function extractWindow(desc?: string): { from: string; to: string } {
  const m = desc?.match(/SLA Window:\s*(\d{2}:\d{2})\s*[–-]\s*(\d{2}:\d{2})/);
  return m ? { from: m[1], to: m[2] } : { from: '', to: '' };
}

function mergeWindowDesc(desc: string | undefined, from: string, to: string): string | undefined {
  const cleaned = (desc ?? '').replace(/\s*SLA Window:\s*\d{2}:\d{2}\s*[–-]\s*\d{2}:\d{2}/g, '').trim();
  if (!from || !to) return cleaned || undefined;
  const tag = `SLA Window: ${from}–${to}`;
  return cleaned ? `${cleaned} | ${tag}` : tag;
}

export const ActivityConfigPage: React.FC = () => {
  const qc = useQueryClient();
  const { showAlert, showConfirm } = useAlert();
  const [form, setForm] = useState({
    moduleId: '',
    code: '',
    name: '',
    version: '1',
    activityType: 'STANDARD',
    slaDurationMinutes: '120',
    slaFrom: '10:00',
    slaTo: '12:00',
    timerDurationMinutes: '45',
    allowPause: false,
  });
  const [editing, setEditing] = useState<(ActivityRow & { slaFrom?: string; slaTo?: string }) | null>(null);

  const { data: modules } = useQuery<PagedResult<{ id: number; name: string }>>({
    queryKey: ['modules'],
    queryFn: async () => (await api.get('/modules', { params: { pageSize: 100 } })).data,
  });
  const { data } = useQuery<PagedResult<ActivityRow>>({
    queryKey: ['activity-defs'],
    queryFn: async () => (await api.get('/activities', { params: { pageSize: 100 } })).data,
  });

  const createMutation = useMutation({
    mutationFn: () => {
      const computedSla =
        form.activityType === 'STANDARD'
          ? calcWindowMinutes(form.slaFrom, form.slaTo) ?? Number(form.slaDurationMinutes)
          : null;
      return api.post('/activities', {
        moduleId: Number(form.moduleId),
        code: form.code.trim() ? form.code.trim().toUpperCase() : null,
        version: Number(form.version) || 1,
        name: form.name.trim(),
        description:
          form.activityType === 'STANDARD'
            ? mergeWindowDesc(undefined, form.slaFrom, form.slaTo)
            : undefined,
        activityType: form.activityType,
        slaDurationMinutes: computedSla,
        timerDurationMinutes: form.activityType === 'TIMER' ? Number(form.timerDurationMinutes) : null,
        allowPause: form.activityType === 'TIMER' ? form.allowPause : false,
      });
    },
    onSuccess: (res) => {
      const created = res.data as ActivityRow;
      showAlert(
        'success',
        'Activity Created',
        `Activity "${created.name}" saved with code "${created.code} v${created.version}"${
          created.activityType === 'STANDARD' && created.slaDurationMinutes
            ? ` (${created.slaDurationMinutes}m SLA${form.slaFrom && form.slaTo ? ` · ${form.slaFrom}–${form.slaTo}` : ''})`
            : ''
        }.`,
      );
      setForm({ ...form, code: '', name: '', version: '1', allowPause: false });
      qc.invalidateQueries({ queryKey: ['activity-defs'] });
    },
  });

  const updateMutation = useMutation({
    mutationFn: (row: ActivityRow & { slaFrom?: string; slaTo?: string }) =>
      api.put(`/activities/${row.id}`, {
        name: row.name,
        version: Number(row.version),
        description:
          row.activityType === 'STANDARD'
            ? mergeWindowDesc(row.description, row.slaFrom ?? '', row.slaTo ?? '')
            : row.description,
        slaDurationMinutes:
          row.activityType === 'STANDARD'
            ? calcWindowMinutes(row.slaFrom ?? '', row.slaTo ?? '') ?? Number(row.slaDurationMinutes)
            : null,
        timerDurationMinutes: row.activityType === 'TIMER' ? Number(row.timerDurationMinutes) : null,
        allowPause: row.activityType === 'TIMER' ? row.allowPause : false,
        isActive: row.isActive,
      }),
    onSuccess: () => {
      showAlert('success', 'Activity Updated', 'Activity definition updated successfully.');
      setEditing(null);
      qc.invalidateQueries({ queryKey: ['activity-defs'] });
    },
  });

  const toggleActiveMutation = useMutation({
    mutationFn: (row: ActivityRow) => api.patch(`/activities/${row.id}/active`, { isActive: !row.isActive }),
    onSuccess: () => {
      showAlert('info', 'Status Updated', 'Activity active status has been toggled.');
      qc.invalidateQueries({ queryKey: ['activity-defs'] });
    },
  });

  const newVersionMutation = useMutation({
    mutationFn: (id: number) => api.post(`/activities/${id}/new-version`),
    onSuccess: (res) => {
      const created = res.data as ActivityRow;
      qc.invalidateQueries({ queryKey: ['activity-defs'] });
      showConfirm(
        `Created ${created.code} v${created.version}`,
        `New editable version v${created.version} was created successfully. Created it by mistake? Click Undo to remove it.`,
        () => deleteMutation.mutate(created.id),
        { type: 'success', confirmLabel: 'Undo (Delete)', cancelLabel: 'Keep v' + created.version },
      );
    },
  });

  const deleteMutation = useMutation({
    mutationFn: (id: number) => api.delete(`/activities/${id}`),
    onSuccess: () => {
      showAlert('success', 'Activity Deleted', 'Unused activity definition has been deleted.');
      qc.invalidateQueries({ queryKey: ['activity-defs'] });
    },
  });

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900">Activity Definitions (STANDARD & TIMER)</h1>
      <div className="card space-y-3 p-5">
        <div className="grid gap-3 md:grid-cols-6">
          <select className="input" value={form.moduleId} onChange={(e) => setForm({ ...form, moduleId: e.target.value })}>
            <option value="">Select Module</option>
            {(modules?.items ?? []).map((m) => <option key={m.id} value={m.id}>{m.name}</option>)}
          </select>
          <input className="input" placeholder="Code (optional — auto-generated)" value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} />
          <input className="input" placeholder="Activity Name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
          <select className="input" value={form.activityType} onChange={(e) => setForm({ ...form, activityType: e.target.value })}>
            <option value="STANDARD">STANDARD</option>
            <option value="TIMER">TIMER</option>
          </select>
          {form.activityType === 'STANDARD' ? (
            <input
              className="input"
              type="number"
              min={1}
              placeholder="SLA min"
              value={form.slaDurationMinutes}
              onChange={(e) => setForm({ ...form, slaDurationMinutes: e.target.value, slaFrom: '', slaTo: '' })}
            />
          ) : (
            <input className="input" type="number" min={1} placeholder="Timer min" value={form.timerDurationMinutes} onChange={(e) => setForm({ ...form, timerDurationMinutes: e.target.value })} />
          )}
          <button
            className="btn-primary justify-center"
            onClick={() => createMutation.mutate()}
            disabled={
              createMutation.isPending ||
              !form.moduleId ||
              !form.name.trim() ||
              (form.activityType === 'STANDARD' && isWindowInvalid(form.slaFrom, form.slaTo))
            }
          >
            <Plus className="h-4 w-4" /> {createMutation.isPending ? 'Saving...' : 'Create'}
          </button>
        </div>
        <div className="flex flex-wrap items-center gap-4 text-xs text-gray-600">
          <label className="flex items-center gap-1.5">
            Version:
            <input className="input w-20 py-1 text-xs" type="number" min={1} value={form.version} onChange={(e) => setForm({ ...form, version: e.target.value })} />
          </label>
          {form.activityType === 'STANDARD' && (
            <>
              <label className="flex items-center gap-1.5 font-medium text-gray-700">
                From:
                <input
                  className="input w-28 py-1 font-mono text-xs"
                  type="time"
                  value={form.slaFrom}
                  onChange={(e) => {
                    const slaFrom = e.target.value;
                    const mins = calcWindowMinutes(slaFrom, form.slaTo);
                    setForm({ ...form, slaFrom, ...(mins ? { slaDurationMinutes: String(mins) } : {}) });
                  }}
                />
              </label>
              <label className="flex items-center gap-1.5 font-medium text-gray-700">
                To:
                <input
                  className="input w-28 py-1 font-mono text-xs"
                  type="time"
                  value={form.slaTo}
                  onChange={(e) => {
                    const slaTo = e.target.value;
                    const mins = calcWindowMinutes(form.slaFrom, slaTo);
                    setForm({ ...form, slaTo, ...(mins ? { slaDurationMinutes: String(mins) } : {}) });
                  }}
                />
              </label>
              {form.slaFrom && form.slaTo && (() => {
                const mins = calcWindowMinutes(form.slaFrom, form.slaTo);
                return mins ? (
                  <span className="rounded-md bg-blue-50 px-2 py-1 font-mono text-[11px] font-semibold text-blue-600">
                    {form.slaFrom}–{form.slaTo} = {formatDurationLabel(mins)} SLA
                  </span>
                ) : (
                  <span className="rounded-md bg-[#fef1f2] px-2 py-1 text-[11px] font-semibold text-[#9f1239]">
                    To Time must be after From Time.
                  </span>
                );
              })()}
            </>
          )}
          {form.activityType === 'TIMER' && (
            <label className="flex items-center gap-2 font-medium">
              <input type="checkbox" checked={form.allowPause} onChange={(e) => setForm({ ...form, allowPause: e.target.checked })} />
              Allow Pause / Resume
            </label>
          )}
        </div>
      </div>

      {/* Edit Modal */}
      {editing && (
        <div className="fixed inset-0 z-40 flex items-center justify-center bg-gray-900/50 p-4 backdrop-blur-sm">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl">
            <div className="mb-4 flex items-center justify-between">
              <h2 className="text-lg font-bold text-gray-900">Edit {editing.code} v{editing.version}</h2>
              <button onClick={() => setEditing(null)} className="rounded p-1 hover:bg-gray-100"><X className="h-4 w-4" /></button>
            </div>
            <div className="space-y-3">
              <div>
                <label className="mb-1 block text-xs font-semibold text-gray-600">Name</label>
                <input className="input" value={editing.name} onChange={(e) => setEditing({ ...editing, name: e.target.value })} />
              </div>
              <div>
                <label className="mb-1 block text-xs font-semibold text-gray-600">Version</label>
                <input className="input" type="number" min={1} value={editing.version} onChange={(e) => setEditing({ ...editing, version: Number(e.target.value) })} />
              </div>
              {editing.activityType === 'STANDARD' ? (
                <div className="space-y-3">
                  <div className="grid grid-cols-2 gap-3">
                    <div>
                      <label className="mb-1 block text-xs font-semibold text-gray-600">SLA From Time</label>
                      <input
                        className="input font-mono text-xs"
                        type="time"
                        value={editing.slaFrom ?? ''}
                        onChange={(e) => {
                          const slaFrom = e.target.value;
                          const mins = calcWindowMinutes(slaFrom, editing.slaTo ?? '');
                          setEditing({ ...editing, slaFrom, ...(mins ? { slaDurationMinutes: mins } : {}) });
                        }}
                      />
                    </div>
                    <div>
                      <label className="mb-1 block text-xs font-semibold text-gray-600">SLA To Time</label>
                      <input
                        className="input font-mono text-xs"
                        type="time"
                        value={editing.slaTo ?? ''}
                        onChange={(e) => {
                          const slaTo = e.target.value;
                          const mins = calcWindowMinutes(editing.slaFrom ?? '', slaTo);
                          setEditing({ ...editing, slaTo, ...(mins ? { slaDurationMinutes: mins } : {}) });
                        }}
                      />
                    </div>
                  </div>
                  {editing.slaFrom && editing.slaTo && (() => {
                    const mins = calcWindowMinutes(editing.slaFrom, editing.slaTo);
                    return mins ? (
                      <div className="rounded-md bg-blue-50 px-2.5 py-1.5 font-mono text-[11px] font-semibold text-blue-600">
                        {editing.slaFrom}–{editing.slaTo} = {formatDurationLabel(mins)} SLA
                      </div>
                    ) : (
                      <div className="rounded-md bg-[#fef1f2] px-2.5 py-1.5 text-[11px] font-semibold text-[#9f1239]">
                        SLA To Time must be after SLA From Time.
                      </div>
                    );
                  })()}
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-gray-600">SLA Duration (minutes)</label>
                    <input
                      className="input"
                      type="number"
                      min={1}
                      value={editing.slaDurationMinutes ?? 60}
                      onChange={(e) =>
                        setEditing({ ...editing, slaDurationMinutes: Number(e.target.value), slaFrom: '', slaTo: '' })
                      }
                    />
                  </div>
                </div>
              ) : (
                <>
                  <div>
                    <label className="mb-1 block text-xs font-semibold text-gray-600">Timer Duration (minutes)</label>
                    <input className="input" type="number" min={1} value={editing.timerDurationMinutes ?? 45} onChange={(e) => setEditing({ ...editing, timerDurationMinutes: Number(e.target.value) })} />
                  </div>
                  <label className="flex items-center gap-2 text-xs font-medium text-gray-700">
                    <input type="checkbox" checked={editing.allowPause} onChange={(e) => setEditing({ ...editing, allowPause: e.target.checked })} />
                    Allow Pause / Resume
                  </label>
                </>
              )}
              <div className="flex justify-end gap-2 pt-2">
                <button className="btn-secondary" onClick={() => setEditing(null)}>Cancel</button>
                <button
                  className="btn-primary"
                  disabled={
                    updateMutation.isPending ||
                    (editing.activityType === 'STANDARD' && isWindowInvalid(editing.slaFrom, editing.slaTo))
                  }
                  onClick={() => updateMutation.mutate(editing)}
                >
                  {updateMutation.isPending ? 'Saving...' : 'Save Changes'}
                </button>
              </div>
            </div>
          </div>
        </div>
      )}

      <div className="card overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b bg-gray-50 text-xs uppercase text-gray-500">
            <tr>
              <th className="px-4 py-3">Code / Ver</th>
              <th className="px-4 py-3">Name</th>
              <th className="px-4 py-3">Module</th>
              <th className="px-4 py-3">Type</th>
              <th className="px-4 py-3">Duration</th>
              <th className="px-4 py-3">Status</th>
              <th className="px-4 py-3">Actions</th>
            </tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {(data?.items ?? []).map((a) => (
              <tr key={a.id} className="hover:bg-gray-50">
                <td className="px-4 py-3 font-mono text-xs">{a.code} v{a.version}</td>
                <td className="px-4 py-3 font-medium">{a.name}</td>
                <td className="px-4 py-3 text-gray-600">{a.moduleName}</td>
                <td className="px-4 py-3"><span className={`badge ${a.activityType === 'TIMER' ? 'bg-[#fef6e6] text-[#9a5b06] ring-1 ring-inset ring-[#f5e1b8]' : 'bg-blue-50 ring-1 ring-inset ring-blue-200 text-blue-700'}`}>{a.activityType}</span></td>
                <td className="px-4 py-3 text-gray-600">
                  {a.activityType === 'STANDARD' ? (
                    <div>
                      <span>{a.slaDurationMinutes}m SLA</span>
                      {(() => {
                        const w = extractWindow(a.description);
                        return w.from && w.to ? (
                          <div className="font-mono text-[11px] font-medium text-blue-600">{w.from}–{w.to}</div>
                        ) : null;
                      })()}
                    </div>
                  ) : `${a.timerDurationMinutes}m active ${a.allowPause ? '(pausable)' : ''}`}
                </td>
                <td className="px-4 py-3">
                  <button
                    onClick={() => toggleActiveMutation.mutate(a)}
                    className={`badge cursor-pointer ${a.isActive ? 'bg-[#edf7f1] text-[#166534] ring-1 ring-inset ring-[#cde8d8]' : 'bg-gray-200 text-gray-600'}`}
                  >
                    {a.isActive ? 'Active' : 'Inactive'}
                  </button>
                </td>
                <td className="px-4 py-3">
                  <div className="flex items-center gap-1.5">
                    <button
                      className="btn-secondary py-1 px-2 text-xs"
                      onClick={() => {
                        const w = extractWindow(a.description);
                        setEditing({ ...a, slaFrom: w.from, slaTo: w.to });
                      }}
                      title="Edit"
                    >
                      <Pencil className="h-3.5 w-3.5" /> Edit
                    </button>
                    <button
                      className="btn-secondary py-1 px-2 text-xs"
                      onClick={() =>
                        showConfirm(
                          `Create Version v${a.version + 1}?`,
                          `Create a new editable copy of "${a.code} v${a.version}" (${a.name}) as v${a.version + 1}?`,
                          () => newVersionMutation.mutate(a.id),
                          { type: 'info', confirmLabel: `Create v${a.version + 1}`, cancelLabel: 'Cancel' },
                        )
                      }
                      title="Create New Version (for changing published activity)"
                    >
                      <CopyPlus className="h-3.5 w-3.5" /> v{a.version + 1}
                    </button>
                    <button
                      className="btn-secondary py-1 px-2 text-xs text-red-700 hover:bg-red-50"
                      onClick={() =>
                        showConfirm(
                          'Delete Activity?',
                          `Are you sure you want to delete "${a.code} v${a.version}"? This is only allowed if it is not used in any workflow.`,
                          () => deleteMutation.mutate(a.id),
                          { type: 'error', confirmLabel: 'Yes, Delete', cancelLabel: 'Cancel' },
                        )
                      }
                      title="Delete unused activity"
                    >
                      <Trash2 className="h-3.5 w-3.5" />
                    </button>
                  </div>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};

export const WorkflowDesignerPage: React.FC = () => {
  const qc = useQueryClient();
  const { showAlert, showConfirm } = useAlert();
  const [selectedId, setSelectedId] = useState<number | null>(null);
  const [draftSteps, setDraftSteps] = useState<{ stepCode: string; activityDefId: number; name: string }[]>([]);
  const [newWf, setNewWf] = useState({ moduleId: '', code: '', name: '', description: '' });
  const [pickActivityId, setPickActivityId] = useState('');
  const [editingWf, setEditingWf] = useState<{ id: number; name: string; description: string } | null>(null);

  const { data: modules } = useQuery<PagedResult<{ id: number; name: string; code: string }>>({
    queryKey: ['modules'],
    queryFn: async () => (await api.get('/modules', { params: { pageSize: 100 } })).data,
  });

  const { data: activities } = useQuery<PagedResult<ActivityRow>>({
    queryKey: ['activity-defs'],
    queryFn: async () => (await api.get('/activities', { params: { pageSize: 100 } })).data,
  });

  const { data: workflows } = useQuery<PagedResult<WorkflowDefDto>>({
    queryKey: ['workflows'],
    queryFn: async () => (await api.get('/workflows', { params: { pageSize: 100 } })).data,
  });

  const createWfMutation = useMutation({
    mutationFn: () => {
      const mod = modules?.items.find((m) => m.id === Number(newWf.moduleId));
      const autoCode = newWf.code.trim()
        ? newWf.code.trim().toUpperCase().replace(/[^A-Z0-9]+/g, '_')
        : `${(mod?.code ?? 'WF').slice(0, 6)}_${newWf.name.trim().toUpperCase().replace(/[^A-Z0-9]+/g, '_').slice(0, 20)}`;
      return api.post('/workflows', {
        moduleId: Number(newWf.moduleId),
        code: autoCode,
        name: newWf.name.trim(),
        description: newWf.description.trim() || null,
        version: 1,
      });
    },
    onSuccess: (res) => {
      const created = res.data as WorkflowDefDto;
      setNewWf({ moduleId: '', code: '', name: '', description: '' });
      setSelectedId(created.id);
      setDraftSteps([]);
      showAlert('success', 'Workflow Created', `Draft workflow "${created.name}" (${created.code} v${created.version}) created! Now add steps on the right.`);
      qc.invalidateQueries({ queryKey: ['workflows'] });
    },
  });

  const updateWfMutation = useMutation({
    mutationFn: (payload: { id: number; name: string; description: string }) =>
      api.put(`/workflows/${payload.id}`, { name: payload.name, description: payload.description || null }),
    onSuccess: () => {
      setEditingWf(null);
      showAlert('success', 'Workflow Updated', 'Draft workflow details updated successfully.');
      qc.invalidateQueries({ queryKey: ['workflows'] });
    },
  });

  const deleteWfMutation = useMutation({
    mutationFn: (id: number) => api.delete(`/workflows/${id}`),
    onSuccess: () => {
      setSelectedId(null);
      setDraftSteps([]);
      showAlert('success', 'Workflow Deleted', 'Draft workflow has been deleted.');
      qc.invalidateQueries({ queryKey: ['workflows'] });
    },
  });

  const publishMutation = useMutation({
    mutationFn: (id: number) => api.post(`/workflows/${id}/publish`),
    onSuccess: () => {
      showAlert('success', 'Workflow Published', 'Workflow definition has been validated and published! You can now start runs from Workflows.');
      qc.invalidateQueries({ queryKey: ['workflows'] });
      qc.invalidateQueries({ queryKey: ['published-workflows'] });
    },
  });

  const saveOrderMutation = useMutation({
    mutationFn: (id: number) =>
      api.put(`/workflows/${id}/steps`, {
        steps: draftSteps.map((s, idx) => ({
          stepCode: `A${idx + 1}`,
          activityDefId: s.activityDefId,
          isStart: idx === 0,
          isEnd: idx === draftSteps.length - 1,
          nextStepCode: idx < draftSteps.length - 1 ? `A${idx + 2}` : null,
        })),
      }),
    onSuccess: () => {
      showAlert('success', 'Steps Saved', 'Linear workflow steps have been saved to PostgreSQL.');
      qc.invalidateQueries({ queryKey: ['workflows'] });
    },
  });

  const selected = workflows?.items.find((w) => w.id === selectedId);
  const usedActivityIds = new Set(draftSteps.map((s) => s.activityDefId));
  const availableActivities = (activities?.items ?? []).filter(
    (a) => a.isActive && (!selected || a.moduleId === selected.moduleId) && !usedActivityIds.has(a.id),
  );

  const selectWorkflow = (wf: WorkflowDefDto) => {
    setSelectedId(wf.id);
    setDraftSteps(wf.steps.map((s) => ({ stepCode: s.stepCode, activityDefId: s.activityDefId, name: s.activityName })));
    setPickActivityId('');
  };

  const addStep = () => {
    const act = availableActivities.find((a) => a.id === Number(pickActivityId));
    if (!act) return;
    if (draftSteps.some((s) => s.activityDefId === act.id)) {
      showAlert('warning', 'Duplicate Step Blocked', `"${act.name}" is already in this workflow.`);
      return;
    }
    setDraftSteps((prev) => [
      ...prev,
      { stepCode: `A${prev.length + 1}`, activityDefId: act.id, name: act.name },
    ]);
    setPickActivityId('');
  };

  const removeStep = (index: number) => {
    setDraftSteps((prev) => prev.filter((_, i) => i !== index).map((s, i) => ({ ...s, stepCode: `A${i + 1}` })));
  };

  const moveStep = (index: number, dir: -1 | 1) => {
    const target = index + dir;
    if (target < 0 || target >= draftSteps.length) return;
    const copy = [...draftSteps];
    [copy[index], copy[target]] = [copy[target], copy[index]];
    setDraftSteps(copy.map((s, i) => ({ ...s, stepCode: `A${i + 1}` })));
  };

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900">Visual Linear Workflow Designer</h1>

      {/* Dynamic Create New Workflow */}
      <div className="card p-5">
        <h2 className="mb-3 text-sm font-semibold text-gray-900">Create New Workflow (DRAFT)</h2>
        <div className="grid gap-3 md:grid-cols-4">
          <select className="input" value={newWf.moduleId} onChange={(e) => setNewWf({ ...newWf, moduleId: e.target.value })}>
            <option value="">Select Module...</option>
            {(modules?.items ?? []).map((m) => <option key={m.id} value={m.id}>{m.name}</option>)}
          </select>
          <input className="input" placeholder="Workflow Name (e.g. Purchase Approval)" value={newWf.name} onChange={(e) => setNewWf({ ...newWf, name: e.target.value })} />
          <input className="input" placeholder="Code (optional — auto-generated)" value={newWf.code} onChange={(e) => setNewWf({ ...newWf, code: e.target.value })} />
          <button
            className="btn-primary justify-center"
            disabled={createWfMutation.isPending || !newWf.moduleId || !newWf.name.trim()}
            onClick={() => createWfMutation.mutate()}
          >
            <Plus className="h-4 w-4" /> {createWfMutation.isPending ? 'Creating...' : 'Create Workflow'}
          </button>
        </div>
      </div>

      <div className="grid gap-6 lg:grid-cols-3">
        <div className="card space-y-2 p-4">
          <h2 className="mb-2 text-sm font-semibold text-gray-900">Workflow Definitions</h2>
          {(workflows?.items ?? []).map((wf) => (
            <button
              key={wf.id}
              onClick={() => selectWorkflow(wf)}
              className={`w-full rounded-lg border p-3 text-left transition ${selectedId === wf.id ? 'border-blue-600 bg-blue-50' : 'border-gray-200 hover:bg-gray-50'}`}
            >
              <div className="flex items-center justify-between">
                <span className="font-semibold text-gray-900">{wf.name}</span>
                <span className={`badge ${wf.status === 'PUBLISHED' ? 'bg-[#edf7f1] text-[#166534] ring-1 ring-inset ring-[#cde8d8]' : 'bg-[#fef6e6] text-[#9a5b06] ring-1 ring-inset ring-[#f5e1b8]'}`}>{wf.status}</span>
              </div>
              <div className="mt-1 text-xs text-gray-500">{wf.code} v{wf.version} • {wf.steps.length} steps</div>
            </button>
          ))}
        </div>

        <div className="card p-6 lg:col-span-2">
          {!selected ? (
            <div className="py-12 text-center text-sm text-gray-500">Create a new workflow above or select one on the left to add, reorder, and publish steps.</div>
          ) : (
            <div className="space-y-4">
              <div className="flex flex-wrap items-center justify-between gap-2">
                <div>
                  <h2 className="text-lg font-bold text-gray-900">{selected.name}</h2>
                  <p className="text-xs text-gray-500">{selected.moduleName} • {selected.code} v{selected.version}</p>
                </div>
                <div className="flex gap-2">
                  {selected.status === 'DRAFT' && (
                    <>
                      <button
                        className="btn-secondary"
                        onClick={() => setEditingWf({ id: selected.id, name: selected.name, description: selected.description || '' })}
                        title="Edit workflow name & description"
                      >
                        <Pencil className="h-4 w-4" /> Edit
                      </button>
                      <button
                        className="btn-secondary text-red-700 hover:bg-red-50"
                        onClick={() =>
                          showConfirm(
                            'Delete Workflow?',
                            `Are you sure you want to delete draft workflow "${selected.name} v${selected.version}"?`,
                            () => deleteWfMutation.mutate(selected.id),
                            { type: 'error', confirmLabel: 'Yes, Delete', cancelLabel: 'Cancel' },
                          )
                        }
                        title="Delete draft workflow"
                      >
                        <Trash2 className="h-4 w-4" /> Delete
                      </button>
                      <button className="btn-secondary" disabled={saveOrderMutation.isPending || draftSteps.length === 0} onClick={() => saveOrderMutation.mutate(selected.id)}>
                        Save Steps
                      </button>
                      <button
                        className="btn-primary"
                        disabled={publishMutation.isPending || selected.steps.length === 0}
                        onClick={() =>
                          showConfirm(
                            'Publish Workflow?',
                            `Publish "${selected.name} v${selected.version}"? Published workflows are frozen for running instances.`,
                            () => publishMutation.mutate(selected.id),
                            { type: 'info', confirmLabel: 'Publish', cancelLabel: 'Cancel' },
                          )
                        }
                      >
                        <Rocket className="h-4 w-4" /> Publish
                      </button>
                    </>
                  )}
                </div>
              </div>

              {/* Add Step bar for DRAFT workflows */}
              {selected.status === 'DRAFT' && (
                <div className="flex flex-wrap items-center gap-2 rounded-lg border border-dashed border-[#e8c6b8] bg-blue-50/70 p-3">
                  <select className="input flex-1 text-xs" value={pickActivityId} onChange={(e) => setPickActivityId(e.target.value)}>
                    <option value="">Select Activity to add as next step...</option>
                    {availableActivities.map((a) => (
                      <option key={a.id} value={a.id}>{a.name} ({a.code} v{a.version} • {a.activityType})</option>
                    ))}
                  </select>
                  <button className="btn-primary py-1.5 text-xs" disabled={!pickActivityId} onClick={addStep}>
                    <Plus className="h-3.5 w-3.5" /> Add Step
                  </button>
                </div>
              )}

              <div className="flex flex-col items-center space-y-2 py-4">
                {draftSteps.length === 0 && (
                  <div className="py-6 text-xs text-gray-400">No steps yet — use the selector above to add your first activity!</div>
                )}
                {draftSteps.map((s, idx) => (
                  <React.Fragment key={`${s.stepCode}-${idx}`}>
                    <div className="flex w-full max-w-md items-center justify-between rounded-xl border border-gray-200 bg-gray-50 p-4">
                      <div>
                        <div className="text-xs font-bold text-blue-600">
                          {s.stepCode} {idx === 0 ? '• START' : idx === draftSteps.length - 1 ? '• END' : ''}
                        </div>
                        <div className="font-semibold text-gray-900">{s.name}</div>
                      </div>
                      {selected.status === 'DRAFT' && (
                        <div className="flex gap-1">
                          <button className="rounded p-1 hover:bg-gray-200" onClick={() => moveStep(idx, -1)} aria-label="Move up"><ArrowUp className="h-4 w-4" /></button>
                          <button className="rounded p-1 hover:bg-gray-200" onClick={() => moveStep(idx, 1)} aria-label="Move down"><ArrowDown className="h-4 w-4" /></button>
                          <button className="rounded p-1 text-red-600 hover:bg-red-100" onClick={() => removeStep(idx)} aria-label="Remove step"><Trash2 className="h-4 w-4" /></button>
                        </div>
                      )}
                    </div>
                    {idx < draftSteps.length - 1 && <div className="h-5 w-0.5 bg-blue-600" />}
                  </React.Fragment>
                ))}
              </div>
            </div>
          )}
        </div>
      </div>

      {/* Edit Draft Workflow Modal */}
      {editingWf && (
        <div className="fixed inset-0 z-40 flex items-center justify-center bg-gray-900/50 p-4 backdrop-blur-sm">
          <div className="w-full max-w-md rounded-2xl bg-white p-6 shadow-2xl">
            <div className="mb-4 flex items-center justify-between">
              <h2 className="text-lg font-bold text-gray-900">Edit Draft Workflow</h2>
              <button onClick={() => setEditingWf(null)} className="rounded p-1 hover:bg-gray-100"><X className="h-4 w-4" /></button>
            </div>
            <div className="space-y-3">
              <div>
                <label className="mb-1 block text-xs font-semibold text-gray-600">Workflow Name</label>
                <input className="input" value={editingWf.name} onChange={(e) => setEditingWf({ ...editingWf, name: e.target.value })} />
              </div>
              <div>
                <label className="mb-1 block text-xs font-semibold text-gray-600">Description</label>
                <input className="input" value={editingWf.description} onChange={(e) => setEditingWf({ ...editingWf, description: e.target.value })} />
              </div>
              <div className="flex justify-end gap-2 pt-2">
                <button className="btn-secondary" onClick={() => setEditingWf(null)}>Cancel</button>
                <button
                  className="btn-primary"
                  disabled={updateWfMutation.isPending || !editingWf.name.trim()}
                  onClick={() => updateWfMutation.mutate(editingWf)}
                >
                  {updateWfMutation.isPending ? 'Saving...' : 'Save Changes'}
                </button>
              </div>
            </div>
          </div>
        </div>
      )}
    </div>
  );
};
