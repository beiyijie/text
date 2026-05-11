import { http } from './http';

export interface Environment {
  id: number;
  projectId: number;
  name: string;
  baseUrl: string;
  headersJson: string;
  variablesJson: string;
  timeoutMs: number;
  envType: string;
}

export interface EnvironmentPayload {
  name: string;
  baseUrl: string;
  headersJson?: string;
  variablesJson?: string;
  timeoutMs?: number;
  envType?: string;
}

export function listEnvironments(projectId: number): Promise<Environment[]> {
  return http.get(`/projects/${projectId}/environments`);
}

export function createEnvironment(projectId: number, payload: EnvironmentPayload): Promise<Environment> {
  return http.post(`/projects/${projectId}/environments`, payload);
}

export function updateEnvironment(envId: number, payload: EnvironmentPayload): Promise<Environment> {
  return http.put(`/environments/${envId}`, payload);
}

export function deleteEnvironment(envId: number): Promise<void> {
  return http.delete(`/environments/${envId}`);
}
