import { api } from './api';
import { AuthUser } from '../types';

export interface LoginResponse {
  accessToken: string;
  expiresAt: string;
  user: AuthUser;
}

export const authService = {
  async loginWithDevToken(tenantCode: string, subjectRef: string): Promise<LoginResponse> {
    const { data } = await api.post<LoginResponse>('/auth/dev-token', { tenantCode, subjectRef });
    return data;
  },
  async me() {
    const { data } = await api.get('/auth/me');
    return data;
  },
};
