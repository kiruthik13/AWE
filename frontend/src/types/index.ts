export interface PagedResult<T> {
  items: T[];
  totalCount: number;
  page: number;
  pageSize: number;
  totalPages: number;
}

export interface AuthUser {
  id: number;
  tenantId: number;
  tenantCode: string;
  subjectRef: string;
  displayName: string;
  email: string;
  roles: string[];
}

export interface DashboardSummary {
  activeWorkflows: number;
  completedWorkflows: number;
  pendingActivities: number;
  inProgressActivities: number;
  overdueActivities: number;
  runningTimers: number;
  reviewRequests: number;
  openEscalations: number;
  unreadNotifications: number;
}

export interface WorkflowStepDto {
  id: number;
  workflowDefId: number;
  activityDefId: number;
  activityName: string;
  activityType: 'STANDARD' | 'TIMER';
  stepCode: string;
  isStart: boolean;
  isEnd: boolean;
  nextStepId: number | null;
}

export interface WorkflowDefDto {
  id: number;
  moduleId: number;
  moduleName: string;
  code: string;
  version: number;
  name: string;
  description?: string;
  status: 'DRAFT' | 'PUBLISHED' | 'RETIRED';
  steps: WorkflowStepDto[];
}

export interface ActivityInstanceDto {
  id: number;
  workflowInstanceId: number;
  stepId: number;
  stepCode: string;
  activityName: string;
  activityType: 'STANDARD' | 'TIMER';
  slaDurationMinutes?: number;
  timerDurationMinutes?: number;
  allowPause: boolean;
  assigneeId?: number;
  assigneeName?: string;
  status: string;
  priority: number;
  runPosition: number;
  latestPercentDone: number;
  openBlockerCount: number;
  startedAt?: string;
  dueAt?: string;
  resolvedAt?: string;
  completedAt?: string;
}

export interface WorkflowInstanceDto {
  id: number;
  workflowDefId: number;
  workflowCode: string;
  workflowName: string;
  workflowVersion: number;
  businessRef: string;
  requestKey: string;
  status: string;
  startedAt: string;
  endedAt?: string;
  progressPercent: number;
  activities: ActivityInstanceDto[];
}
