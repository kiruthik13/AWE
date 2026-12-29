import { api } from './api';

export const escalationService = {
  rulesForStep: async (stepId: number) => (await api.get(`/escalations/rules/step/${stepId}`)).data,
  createRule: async (payload: unknown) => (await api.post('/escalations/rules', payload)).data,
  listLogs: async (unresolvedOnly = false) =>
    (await api.get('/escalations/logs', { params: { unresolvedOnly } })).data,
  respond: async (logId: number, responseType: 'ACKNOWLEDGED' | 'RESOLVED', remarks?: string) =>
    (await api.post(`/escalations/logs/${logId}/respond`, { responseType, remarks })).data,
};
