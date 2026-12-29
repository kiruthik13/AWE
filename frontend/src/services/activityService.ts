import { api } from './api';
import { ActivityInstanceDto, PagedResult } from '../types';

export const activityService = {
  listDefs: async (pageSize = 100) => (await api.get('/activities', { params: { pageSize } })).data,
  createDef: async (payload: unknown) => (await api.post('/activities', payload)).data,
  getMine: async (): Promise<ActivityInstanceDto[]> => (await api.get('/activity-instances/mine')).data,
  getPendingReviews: async (): Promise<ActivityInstanceDto[]> => (await api.get('/activity-instances/pending-reviews')).data,
  start: async (id: number) => (await api.post(`/activity-instances/${id}/start`)).data,
  assign: async (id: number, assigneeId: number, reason?: string) =>
    (await api.post(`/activity-instances/${id}/assign`, { assigneeId, reason })).data,
  addProgress: async (id: number, percentDone: number, description: string) =>
    (await api.post(`/activity-instances/${id}/progress`, { percentDone, description })).data,
  reportBlocker: async (id: number, severity: string, description: string) =>
    (await api.post(`/activity-instances/${id}/blockers`, { severity, description })).data,
  submitReview: async (id: number, submissionNote?: string) =>
    (await api.post(`/activity-instances/${id}/reviews`, { submissionNote })).data,
  decideReview: async (id: number, reviewId: number, decision: string, remarks?: string) =>
    (await api.post(`/activity-instances/${id}/reviews/${reviewId}/decision`, { decision, remarks })).data,
  confirmCompletion: async (id: number) =>
    (await api.post(`/activity-instances/${id}/confirm-completion`)).data,
  listAuditLogs: async (pageSize = 50): Promise<PagedResult<unknown>> =>
    (await api.get('/audit-logs', { params: { pageSize } })).data,
};
