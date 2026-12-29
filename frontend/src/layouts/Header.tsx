import React from 'react';
import { useNavigate } from 'react-router-dom';
import { LogOut, Bell } from 'lucide-react';
import { useAuth } from '../hooks/useAuth';

export const Header: React.FC = () => {
  const { user, logout } = useAuth();
  const navigate = useNavigate();

  const initials = (user?.displayName ?? 'U')
    .split(' ')
    .map((p) => p[0])
    .join('')
    .slice(0, 2)
    .toUpperCase();

  const handleLogout = () => {
    logout();
    navigate('/login');
  };

  return (
    <header className="sticky top-0 z-20 flex h-14 shrink-0 items-center justify-between border-b border-gray-200 bg-white px-6 lg:px-8">
      <div className="flex items-center gap-2 text-[13px] text-gray-500">
        <span className="font-medium text-gray-900">{user?.tenantCode}</span>
        <span className="text-gray-300">/</span>
        <span>Activity Workflow Engine</span>
      </div>

      <div className="flex items-center gap-2.5">
        <button
          onClick={() => navigate('/notifications')}
          className="flex h-8 w-8 items-center justify-center rounded-md text-gray-500 transition-colors hover:bg-gray-100 hover:text-gray-900"
          aria-label="Notifications"
        >
          <Bell className="h-4 w-4 stroke-[1.75]" />
        </button>

        <div className="h-4 w-px bg-gray-200" />

        <div className="flex items-center gap-2 pl-0.5">
          <div className="flex h-7 w-7 items-center justify-center rounded-full bg-gray-100 text-[11px] font-semibold text-gray-700 ring-1 ring-inset ring-gray-200">
            {initials}
          </div>
          <div className="hidden text-[13px] sm:block">
            <span className="font-medium text-gray-900">{user?.displayName}</span>
            <span className="ml-1.5 text-xs text-gray-400">{user?.roles[0] ?? 'USER'}</span>
          </div>
        </div>

        <button
          onClick={handleLogout}
          className="ml-1 inline-flex items-center gap-1.5 rounded-md border border-gray-200 bg-white px-2.5 py-1 text-xs font-medium text-gray-600 transition-colors hover:bg-gray-50 hover:text-gray-900"
        >
          <LogOut className="h-3.5 w-3.5" />
          Sign out
        </button>
      </div>
    </header>
  );
};
