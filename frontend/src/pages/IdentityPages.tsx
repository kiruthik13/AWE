import React, { useState } from 'react';
import { useMutation, useQuery, useQueryClient } from '@tanstack/react-query';
import { Plus, X } from 'lucide-react';
import { api } from '../services/api';
import { PagedResult } from '../types';

export const CompanyPage: React.FC = () => {
  const qc = useQueryClient();
  const { data } = useQuery({ queryKey: ['tenant'], queryFn: async () => (await api.get('/tenants/current')).data });
  const [name, setName] = useState('');
  const [timeZone, setTimeZone] = useState('');
  const [msg, setMsg] = useState<string | null>(null);

  const updateMutation = useMutation({
    mutationFn: () => api.put('/tenants/current', { name: name || data.name, timeZone: timeZone || data.timeZone, isActive: data.isActive }),
    onSuccess: () => {
      setMsg('Company profile updated.');
      qc.invalidateQueries({ queryKey: ['tenant'] });
    },
  });

  if (!data) return <div className="text-sm text-gray-500">Loading company profile...</div>;
  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900">Company Profile</h1>
      <div className="card space-y-4 p-6">
        <div className="grid gap-4 sm:grid-cols-2">
          <div><div className="text-xs text-gray-500">Tenant Code</div><div className="font-semibold text-gray-900">{data.tenantCode}</div></div>
          <div><div className="text-xs text-gray-500">Status</div><span className="badge bg-[#edf7f1] text-[#166534] ring-1 ring-inset ring-[#cde8d8]">{data.isActive ? 'Active' : 'Inactive'}</span></div>
          <div>
            <label className="mb-1 block text-xs font-medium text-gray-600">Company Name</label>
            <input className="input" defaultValue={data.name} onChange={(e) => setName(e.target.value)} />
          </div>
          <div>
            <label className="mb-1 block text-xs font-medium text-gray-600">Time Zone</label>
            <input className="input" defaultValue={data.timeZone} onChange={(e) => setTimeZone(e.target.value)} />
          </div>
        </div>
        {msg && <div className="text-xs font-medium text-emerald-700">{msg}</div>}
        <button className="btn-primary" onClick={() => updateMutation.mutate()}>Save Changes</button>
      </div>
    </div>
  );
};

export const UsersPage: React.FC = () => {
  const qc = useQueryClient();
  const [search, setSearch] = useState('');
  const [error, setError] = useState<string | null>(null);
  const [form, setForm] = useState({ subjectRef: '', displayName: '', email: '' });
  const [rolePick, setRolePick] = useState<Record<number, string>>({});

  const { data } = useQuery<PagedResult<{ id: number; subjectRef: string; displayName: string; email: string; isActive: boolean; roles: { id: number; roleCode: string }[] }>>({
    queryKey: ['users', search],
    queryFn: async () => (await api.get('/users', { params: { search, pageSize: 50 } })).data,
  });

  const { data: allRoles } = useQuery<PagedResult<{ id: number; roleCode: string; roleName: string; isActive: boolean }>>({
    queryKey: ['roles'],
    queryFn: async () => (await api.get('/roles', { params: { pageSize: 100 } })).data,
  });

  const onErr = (e: unknown) => {
    const msg = (e as { response?: { data?: { message?: string } } })?.response?.data?.message;
    setError(msg || 'Operation failed.');
  };

  const createMutation = useMutation({
    mutationFn: () => api.post('/users', form),
    onSuccess: () => {
      setError(null);
      setForm({ subjectRef: '', displayName: '', email: '' });
      qc.invalidateQueries({ queryKey: ['users'] });
    },
    onError: onErr,
  });

  const assignRoleMutation = useMutation({
    mutationFn: ({ userId, roleId }: { userId: number; roleId: number }) => api.post(`/users/${userId}/roles/${roleId}`),
    onSuccess: () => { setError(null); qc.invalidateQueries({ queryKey: ['users'] }); },
    onError: onErr,
  });

  const removeRoleMutation = useMutation({
    mutationFn: ({ userId, roleId }: { userId: number; roleId: number }) => api.delete(`/users/${userId}/roles/${roleId}`),
    onSuccess: () => { setError(null); qc.invalidateQueries({ queryKey: ['users'] }); },
    onError: onErr,
  });

  const toggleActiveMutation = useMutation({
    mutationFn: (u: { id: number; displayName: string; email: string; isActive: boolean }) =>
      api.put(`/users/${u.id}`, { displayName: u.displayName, email: u.email, isActive: !u.isActive }),
    onSuccess: () => { setError(null); qc.invalidateQueries({ queryKey: ['users'] }); },
    onError: onErr,
  });

  return (
    <div className="space-y-6">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <h1 className="text-2xl font-bold text-gray-900">Users & Role Mapping</h1>
        <input className="input max-w-xs" placeholder="Search users..." value={search} onChange={(e) => setSearch(e.target.value)} />
      </div>

      {error && <div className="rounded-lg border border-red-200 bg-red-50 px-4 py-2 text-sm text-red-700">{error}</div>}

      <div className="card p-5">
        <h2 className="mb-3 text-sm font-semibold text-gray-900">Register User</h2>
        <div className="grid gap-3 md:grid-cols-4">
          <input className="input" placeholder="subject_ref (OIDC)" value={form.subjectRef} onChange={(e) => setForm({ ...form, subjectRef: e.target.value })} />
          <input className="input" placeholder="Display Name" value={form.displayName} onChange={(e) => setForm({ ...form, displayName: e.target.value })} />
          <input className="input" placeholder="Email" value={form.email} onChange={(e) => setForm({ ...form, email: e.target.value })} />
          <button className="btn-primary justify-center" onClick={() => createMutation.mutate()} disabled={!form.subjectRef || !form.displayName || !form.email}>
            <Plus className="h-4 w-4" /> Add User
          </button>
        </div>
      </div>

      <div className="card overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b bg-gray-50 text-xs uppercase text-gray-500">
            <tr><th className="px-4 py-3">Name</th><th className="px-4 py-3">Subject Ref</th><th className="px-4 py-3">Email</th><th className="px-4 py-3">Roles</th><th className="px-4 py-3">Assign Role</th><th className="px-4 py-3">Status</th></tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {(data?.items ?? []).map((u) => (
              <tr key={u.id} className="hover:bg-gray-50">
                <td className="px-4 py-3 font-medium text-gray-900">{u.displayName}</td>
                <td className="px-4 py-3 font-mono text-xs text-gray-600">{u.subjectRef}</td>
                <td className="px-4 py-3 text-gray-600">{u.email}</td>
                <td className="px-4 py-3">
                  <div className="flex flex-wrap gap-1">
                    {u.roles.map((r) => (
                      <span key={r.roleCode} className="badge bg-blue-50 ring-1 ring-inset ring-blue-200 text-blue-700 gap-1">
                        {r.roleCode}
                        <button
                          onClick={() => removeRoleMutation.mutate({ userId: u.id, roleId: r.id })}
                          className="hover:text-red-600"
                          title={`Remove ${r.roleCode}`}
                        >
                          <X className="h-3 w-3" />
                        </button>
                      </span>
                    ))}
                  </div>
                </td>
                <td className="px-4 py-3">
                  <div className="flex items-center gap-1">
                    <select
                      className="input py-1 text-xs"
                      value={rolePick[u.id] || ''}
                      onChange={(e) => setRolePick({ ...rolePick, [u.id]: e.target.value })}
                    >
                      <option value="">Role...</option>
                      {(allRoles?.items ?? []).filter((r) => r.isActive).map((r) => (
                        <option key={r.id} value={r.id}>{r.roleCode}</option>
                      ))}
                    </select>
                    <button
                      className="btn-secondary py-1 px-2 text-xs"
                      disabled={!rolePick[u.id]}
                      onClick={() => assignRoleMutation.mutate({ userId: u.id, roleId: Number(rolePick[u.id]) })}
                    >
                      Add
                    </button>
                  </div>
                </td>
                <td className="px-4 py-3">
                  <button
                    onClick={() => toggleActiveMutation.mutate(u)}
                    className={`badge cursor-pointer ${u.isActive ? 'bg-[#edf7f1] text-[#166534] ring-1 ring-inset ring-[#cde8d8] hover:bg-emerald-200' : 'bg-gray-200 text-gray-600 hover:bg-gray-300'}`}
                  >
                    {u.isActive ? 'Active' : 'Inactive'}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};

export const RolesPage: React.FC = () => {
  const qc = useQueryClient();
  const [form, setForm] = useState({ roleCode: '', roleName: '', description: '' });
  const { data } = useQuery<PagedResult<{ id: number; roleCode: string; roleName: string; description?: string; isActive: boolean }>>({
    queryKey: ['roles'],
    queryFn: async () => (await api.get('/roles', { params: { pageSize: 100 } })).data,
  });

  const createMutation = useMutation({
    mutationFn: () => api.post('/roles', form),
    onSuccess: () => { setForm({ roleCode: '', roleName: '', description: '' }); qc.invalidateQueries({ queryKey: ['roles'] }); },
  });

  const toggleMutation = useMutation({
    mutationFn: (r: { id: number; roleName: string; description?: string; isActive: boolean }) =>
      api.put(`/roles/${r.id}`, { roleName: r.roleName, description: r.description, isActive: !r.isActive }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['roles'] }),
  });

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900">Dynamic Company Roles</h1>
      <div className="card grid gap-3 p-5 md:grid-cols-4">
        <input className="input" placeholder="ROLE_CODE" value={form.roleCode} onChange={(e) => setForm({ ...form, roleCode: e.target.value })} />
        <input className="input" placeholder="Role Name" value={form.roleName} onChange={(e) => setForm({ ...form, roleName: e.target.value })} />
        <input className="input" placeholder="Description" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
        <button className="btn-primary justify-center" onClick={() => createMutation.mutate()} disabled={!form.roleCode || !form.roleName}>
          <Plus className="h-4 w-4" /> Create Role
        </button>
      </div>
      <div className="card overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b bg-gray-50 text-xs uppercase text-gray-500">
            <tr><th className="px-4 py-3">Code</th><th className="px-4 py-3">Name</th><th className="px-4 py-3">Description</th><th className="px-4 py-3">Status</th></tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {(data?.items ?? []).map((r) => (
              <tr key={r.id}>
                <td className="px-4 py-3 font-mono text-xs font-semibold text-gray-900">{r.roleCode}</td>
                <td className="px-4 py-3 font-medium">{r.roleName}</td>
                <td className="px-4 py-3 text-gray-600">{r.description || '—'}</td>
                <td className="px-4 py-3">
                  <button
                    onClick={() => toggleMutation.mutate(r)}
                    className={`badge cursor-pointer ${r.isActive ? 'bg-[#edf7f1] text-[#166534] ring-1 ring-inset ring-[#cde8d8]' : 'bg-gray-200 text-gray-600'}`}
                  >
                    {r.isActive ? 'Active' : 'Inactive'}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};

export const ModulesPage: React.FC = () => {
  const qc = useQueryClient();
  const [form, setForm] = useState({ code: '', name: '', description: '' });
  const { data } = useQuery<PagedResult<{ id: number; code: string; name: string; description?: string; isActive: boolean }>>({
    queryKey: ['modules'],
    queryFn: async () => (await api.get('/modules', { params: { pageSize: 100 } })).data,
  });

  const createMutation = useMutation({
    mutationFn: () => api.post('/modules', form),
    onSuccess: () => { setForm({ code: '', name: '', description: '' }); qc.invalidateQueries({ queryKey: ['modules'] }); },
  });

  const toggleMutation = useMutation({
    mutationFn: (m: { id: number; name: string; description?: string; isActive: boolean }) =>
      api.put(`/modules/${m.id}`, { name: m.name, description: m.description, isActive: !m.isActive }),
    onSuccess: () => qc.invalidateQueries({ queryKey: ['modules'] }),
  });

  return (
    <div className="space-y-6">
      <h1 className="text-2xl font-bold text-gray-900">Company Modules</h1>
      <div className="card grid gap-3 p-5 md:grid-cols-4">
        <input className="input" placeholder="MODULE_CODE" value={form.code} onChange={(e) => setForm({ ...form, code: e.target.value })} />
        <input className="input" placeholder="Module Name" value={form.name} onChange={(e) => setForm({ ...form, name: e.target.value })} />
        <input className="input" placeholder="Business purpose" value={form.description} onChange={(e) => setForm({ ...form, description: e.target.value })} />
        <button className="btn-primary justify-center" onClick={() => createMutation.mutate()} disabled={!form.code || !form.name}>
          <Plus className="h-4 w-4" /> Register Module
        </button>
      </div>
      <div className="card overflow-x-auto">
        <table className="w-full text-left text-sm">
          <thead className="border-b bg-gray-50 text-xs uppercase text-gray-500">
            <tr><th className="px-4 py-3">Code</th><th className="px-4 py-3">Name</th><th className="px-4 py-3">Description</th><th className="px-4 py-3">Status</th></tr>
          </thead>
          <tbody className="divide-y divide-gray-100">
            {(data?.items ?? []).map((m) => (
              <tr key={m.id}>
                <td className="px-4 py-3 font-mono text-xs font-semibold text-gray-900">{m.code}</td>
                <td className="px-4 py-3 font-medium">{m.name}</td>
                <td className="px-4 py-3 text-gray-600">{m.description || '—'}</td>
                <td className="px-4 py-3">
                  <button
                    onClick={() => toggleMutation.mutate(m)}
                    className={`badge cursor-pointer ${m.isActive ? 'bg-[#edf7f1] text-[#166534] ring-1 ring-inset ring-[#cde8d8]' : 'bg-gray-200 text-gray-600'}`}
                  >
                    {m.isActive ? 'Active' : 'Inactive'}
                  </button>
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
    </div>
  );
};
