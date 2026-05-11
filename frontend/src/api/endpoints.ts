import { http } from './http';

export interface ApiModule {
  id: number;
  projectId: number;
  name: string;
  description?: string;
  sortOrder: number;
}

export interface ApiEndpoint {
  id: number;
  projectId: number;
  moduleId?: number;
  name: string;
  method: string;
  path: string;
  description?: string;
  requestSchemaJson?: string;
  responseSchemaJson?: string;
}

export function listModules(projectId: number): Promise<ApiModule[]> {
  return http.get(`/projects/${projectId}/modules`);
}

export function listEndpoints(
  projectId: number,
  params?: { moduleId?: number; method?: string; keyword?: string }
): Promise<ApiEndpoint[]> {
  return http.get(`/projects/${projectId}/endpoints`, { params });
}

export function getEndpoint(apiId: number): Promise<ApiEndpoint> {
  return http.get(`/endpoints/${apiId}`);
}
