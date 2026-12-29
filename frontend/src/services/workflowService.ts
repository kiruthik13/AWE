import { api } from './api';
import { PagedResult, WorkflowDefDto, WorkflowInstanceDto } from '../types';

export const workflowService = {
  listDefs: async (pageSize = 100): Promise<PagedResult<WorkflowDefDto>> =>
    (await api.get('/workflows', { params: { pageSize } })).data,
  getDef: async (id: number): Promise<WorkflowDefDto> => (await api.get(`/workflows/${id}`)).data,
  configureSteps: async (id: number, steps: unknown[]) =>
    (await api.put(`/workflows/${id}/steps`, { steps })).data,
  publish: async (id: number) => (await api.post(`/workflows/${id}/publish`)).data,
  listInstances: async (pageSize = 50): Promise<PagedResult<WorkflowInstanceDto>> =>
    (await api.get('/workflow-instances', { params: { pageSize } })).data,
  startInstance: async (payload: unknown) => (await api.post('/workflow-instances', payload)).data,
  cancelInstance: async (id: number, reason: string) =>
    (await api.post(`/workflow-instances/${id}/cancel`, { reason })).data,
  reorderUpcoming: async (id: number, newActivityInstanceOrder: number[], reason: string) =>
    (await api.post(`/workflow-instances/${id}/reorder-upcoming`, { newActivityInstanceOrder, reason })).data,
};
