import { http } from './http';

export interface LoginRequest {
  username: string;
  password: string;
}

export interface UserProfile {
  id: number;
  username: string;
  nickname: string;
  email?: string;
}

export interface LoginResponse {
  token: string;
  user: UserProfile;
}

export function login(payload: LoginRequest): Promise<LoginResponse> {
  return http.post('/auth/login', payload);
}

export function getCurrentUser(): Promise<UserProfile> {
  return http.get('/auth/me');
}
