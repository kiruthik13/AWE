import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { Loader2 } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';

export const LoginPage: React.FC = () => {
  const { loginWithDevToken } = useAuth();
  const navigate = useNavigate();
  const [tenantCode, setTenantCode] = useState('ACME');
  const [subjectRef, setSubjectRef] = useState('admin-01');
  const [error, setError] = useState<string | null>(null);
  const [loading, setLoading] = useState(false);

  const handleSubmit = async (e: React.FormEvent) => {
    e.preventDefault();
    setError(null);
    setLoading(true);
    try {
      await loginWithDevToken(tenantCode.trim(), subjectRef.trim());
      navigate('/');
    } catch (err: unknown) {
      const msg = (err as { response?: { data?: { message?: string } } })?.response?.data?.message;
      setError(msg || 'Sign-in failed. Verify tenant code, subject_ref, and API status.');
    } finally {
      setLoading(false);
    }
  };

  return (
    <div className="flex min-h-screen flex-col items-center justify-center bg-[#f7f8fa] px-4 py-12">
      <div className="animate-rise w-full max-w-[380px]">
        <div className="mb-6 flex items-center gap-2.5">
          <div className="flex h-8 w-8 items-center justify-center rounded-md bg-gray-900 text-xs font-bold text-white">
            A
          </div>
          <div>
            <div className="text-[15px] font-semibold leading-tight text-gray-900">AWE</div>
            <div className="text-xs text-gray-500">Activity Workflow Engine</div>
          </div>
        </div>

        <div className="rounded-lg border border-gray-200 bg-white p-6 shadow-sm">
          <h1 className="text-lg font-semibold text-gray-900">Sign in to your workspace</h1>
          <p className="mt-1 text-[13px] text-gray-500">
            Enter your tenant code and user reference to continue.
          </p>

          <form onSubmit={handleSubmit} className="mt-5 space-y-4">
            <div>
              <label className="mb-1.5 block text-xs font-medium text-gray-700">
                Tenant code
              </label>
              <input
                className="input font-mono uppercase"
                value={tenantCode}
                onChange={(e) => setTenantCode(e.target.value)}
                placeholder="ACME"
                required
              />
            </div>

            <div>
              <label className="mb-1.5 block text-xs font-medium text-gray-700">
                Subject reference
              </label>
              <input
                className="input font-mono"
                value={subjectRef}
                onChange={(e) => setSubjectRef(e.target.value)}
                placeholder="admin-01"
                required
              />
            </div>

            {error && (
              <div className="rounded-md border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700">
                {error}
              </div>
            )}

            <button type="submit" disabled={loading} className="btn-primary w-full py-2">
              {loading && <Loader2 className="h-3.5 w-3.5 animate-spin" />}
              {loading ? 'Signing in...' : 'Sign in'}
            </button>
          </form>

          <div className="mt-5 border-t border-gray-100 pt-4">
            <div className="mb-2 text-[11px] font-medium text-gray-400">
              Dev accounts
            </div>
            <div className="flex flex-wrap gap-1.5">
              {['admin-01', 'emp-01', 'emp-02', 'lead-01', 'mgr-01'].map((ref) => (
                <button
                  key={ref}
                  type="button"
                  onClick={() => setSubjectRef(ref)}
                  className={`rounded border px-2 py-0.5 font-mono text-[11px] transition-colors ${
                    subjectRef === ref
                      ? 'border-blue-300 bg-blue-50 text-blue-700'
                      : 'border-gray-200 bg-white text-gray-600 hover:bg-gray-50 hover:text-gray-900'
                  }`}
                >
                  {ref}
                </button>
              ))}
            </div>
          </div>
        </div>

        <p className="mt-4 text-center text-[11px] text-gray-400">
          PostgreSQL RLS · Multi-Tenant Engine v3.1
        </p>
      </div>
    </div>
  );
};
