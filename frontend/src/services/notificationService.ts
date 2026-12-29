import { api } from './api';

export const notificationService = {
  inbox: async () => (await api.get('/notifications/inbox')).data,
  markRead: async (id: number) => (await api.post(`/notifications/${id}/read`)).data,
  templates: async () => (await api.get('/notifications/templates')).data,
  upsertTemplate: async (payload: unknown) => (await api.post('/notifications/templates', payload)).data,
};
