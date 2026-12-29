import React from 'react';
import { NavLink } from 'react-router-dom';
import {
  LayoutDashboard,
  Building2,
  Users,
  ShieldCheck,
  Layers,
  GitBranch,
  PlayCircle,
  CheckSquare,
  AlertTriangle,
  Bell,
  FileSearch,
  Clock,
  FileCheck2,
  UserCheck,
  BarChart3,
  Timer,
} from 'lucide-react';
import { useAuth } from '../hooks/useAuth';

const adminNav = [
  {
    label: 'Overview',
    items: [
      { to: '/', label: 'Dashboard', icon: LayoutDashboard },
      { to: '/reports', label: 'Reports', icon: BarChart3 },
      { to: '/notifications', label: 'Notifications', icon: Bell },
    ],
  },
  {
    label: 'Workflows',
    items: [
      { to: '/activities', label: 'Activities', icon: Clock },
      { to: '/workflow-designer', label: 'Designer', icon: GitBranch },
      { to: '/workflows', label: 'Runs', icon: PlayCircle },
      { to: '/assignments', label: 'Assignments', icon: UserCheck },
      { to: '/reviews', label: 'Reviews', icon: FileCheck2 },
      { to: '/timers', label: 'Timers', icon: Timer },
      { to: '/escalations', label: 'Escalations', icon: AlertTriangle },
    ],
  },
  {
    label: 'Settings',
    items: [
      { to: '/tenants', label: 'Company', icon: Building2 },
      { to: '/users', label: 'Users', icon: Users },
      { to: '/roles', label: 'Roles', icon: ShieldCheck },
      { to: '/modules', label: 'Modules', icon: Layers },
      { to: '/audit', label: 'Audit log', icon: FileSearch },
    ],
  },
];

const employeeNav = [
  {
    label: 'Workspace',
    items: [
      { to: '/', label: 'Dashboard', icon: LayoutDashboard },
      { to: '/my-activities', label: 'My activities', icon: CheckSquare },
      { to: '/timers', label: 'Timers', icon: Timer },
      { to: '/notifications', label: 'Notifications', icon: Bell },
    ],
  },
];

export const Sidebar: React.FC = () => {
  const { user, isAdmin } = useAuth();
  const groups = isAdmin ? adminNav : employeeNav;

  return (
    <aside className="sticky top-0 flex h-screen w-56 shrink-0 flex-col border-r border-gray-200 bg-white">
      <div className="flex h-14 shrink-0 items-center gap-2.5 border-b border-gray-200 px-4">
        <div className="flex h-7 w-7 shrink-0 items-center justify-center rounded-md bg-gray-900 text-xs font-bold text-white">
          A
        </div>
        <span className="truncate text-[14px] font-semibold tracking-tight text-gray-900">
          AWE
        </span>
        <span className="ml-auto rounded border border-gray-200 bg-gray-50 px-1.5 py-0.5 font-mono text-[10px] font-medium text-gray-500">
          {user?.tenantCode}
        </span>
      </div>

      <nav className="flex-1 space-y-5 overflow-y-auto px-2.5 py-4">
        {groups.map((group) => (
          <div key={group.label}>
            <div className="mb-1 px-2.5 text-[11px] font-medium text-gray-400">
              {group.label}
            </div>
            <div className="space-y-0.5">
              {group.items.map(({ to, label, icon: Icon }) => (
                <NavLink
                  key={to}
                  to={to}
                  end={to === '/'}
                  className={({ isActive }) =>
                    `group relative flex items-center gap-2.5 rounded-md px-2.5 py-1.5 text-[13px] transition-all duration-150 ${
                      isActive
                        ? 'bg-gray-100 font-medium text-gray-900 before:absolute before:left-0 before:top-1.5 before:bottom-1.5 before:w-[2.5px] before:rounded-full before:bg-blue-600'
                        : 'font-normal text-gray-600 hover:translate-x-[1px] hover:bg-gray-50 hover:text-gray-900'
                    }`
                  }
                >
                  {({ isActive }) => (
                    <>
                      <Icon
                        className={`h-4 w-4 shrink-0 stroke-[1.75] transition-colors duration-150 ${
                          isActive ? 'text-blue-600' : 'text-gray-400 group-hover:text-gray-600'
                        }`}
                      />
                      <span>{label}</span>
                    </>
                  )}
                </NavLink>
              ))}
            </div>
          </div>
        ))}
      </nav>

      <div className="shrink-0 border-t border-gray-200 px-4 py-3 text-[11px] text-gray-400">
        {isAdmin ? 'Admin' : 'Employee'} · v3.1
      </div>
    </aside>
  );
};
