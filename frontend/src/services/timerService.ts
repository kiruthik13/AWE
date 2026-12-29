import { api } from './api';

export const timerService = {
  summary: async (activityInstanceId: number) => (await api.get(`/timers/${activityInstanceId}`)).data,
  startOrResume: async (activityInstanceId: number) => (await api.post(`/timers/${activityInstanceId}/start`)).data,
  pause: async (activityInstanceId: number) => (await api.post(`/timers/${activityInstanceId}/pause`)).data,
  stop: async (activityInstanceId: number) => (await api.post(`/timers/${activityInstanceId}/stop`)).data,
};
