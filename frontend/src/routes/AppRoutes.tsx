import React from 'react';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AdminLayout } from '../layouts/AdminLayout';
import { EmployeeLayout } from '../layouts/EmployeeLayout';
import { useAuth } from '../hooks/useAuth';
import { LoginPage } from '../pages/LoginPage';
import { DashboardPage } from '../pages/DashboardPage';
import { CompanyPage, ModulesPage, RolesPage, UsersPage } from '../pages/IdentityPages';
import { ActivityConfigPage, WorkflowDesignerPage } from '../pages/WorkflowDesignerPage';
import { MyActivitiesPage, WorkflowRunsPage } from '../pages/ExecutionPages';
import { AuditReportsPage, EscalationsPage, NotificationsPage } from '../pages/EscalationNotificationPages';
import { ReportsPage } from '../pages/reports/ReportsPage';
import { AssignmentsPage } from '../pages/assignments/AssignmentsPage';
import { ReviewsPage } from '../pages/reviews/ReviewsPage';
import { TimersPage } from '../pages/timers/TimersPage';

const ProtectedLayout: React.FC = () => {
  const { token, isAdmin } = useAuth();
  if (!token) return <Navigate to="/login" replace />;
  return isAdmin ? <AdminLayout /> : <EmployeeLayout />;
};

const AdminRoute: React.FC<{ children: React.ReactElement }> = ({ children }) => {
  const { isAdmin } = useAuth();
  if (!isAdmin) return <Navigate to="/my-activities" replace />;
  return children;
};

export const AppRoutes: React.FC = () => (
  <BrowserRouter>
    <Routes>
      <Route path="/login" element={<LoginPage />} />
      <Route path="/" element={<ProtectedLayout />}>
        <Route index element={<DashboardPage />} />
        <Route path="notifications" element={<NotificationsPage />} />
        <Route path="my-activities" element={<MyActivitiesPage />} />
        <Route path="timers" element={<TimersPage />} />
        <Route path="reports" element={<AdminRoute><ReportsPage /></AdminRoute>} />
        <Route path="activities" element={<AdminRoute><ActivityConfigPage /></AdminRoute>} />
        <Route path="workflows" element={<AdminRoute><WorkflowRunsPage /></AdminRoute>} />
        <Route path="workflow-designer" element={<AdminRoute><WorkflowDesignerPage /></AdminRoute>} />
        <Route path="assignments" element={<AdminRoute><AssignmentsPage /></AdminRoute>} />
        <Route path="reviews" element={<AdminRoute><ReviewsPage /></AdminRoute>} />
        <Route path="escalations" element={<AdminRoute><EscalationsPage /></AdminRoute>} />
        <Route path="tenants" element={<AdminRoute><CompanyPage /></AdminRoute>} />
        <Route path="users" element={<AdminRoute><UsersPage /></AdminRoute>} />
        <Route path="roles" element={<AdminRoute><RolesPage /></AdminRoute>} />
        <Route path="modules" element={<AdminRoute><ModulesPage /></AdminRoute>} />
        <Route path="audit" element={<AdminRoute><AuditReportsPage /></AdminRoute>} />
        <Route path="*" element={<Navigate to="/" replace />} />
      </Route>
    </Routes>
  </BrowserRouter>
);
