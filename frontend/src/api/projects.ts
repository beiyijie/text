import { http } from './http';

export interface Project {
  id: number;
  name: string;
  description?: string;
  ownerId: number;
  status: string;
}

export interface ProjectOverview {
  projectId: number;
  interfaceCount: number;
  caseCount: number;
  recentPassRate: string;
}

export interface ProjectPayload {
  name: string;
  description?: string;
  status?: string;
}

export function listProjects(): Promise<Project[]> {
  return http.get('/projects');
}

export function createProject(payload: ProjectPayload): Promise<Project> {
  return http.post('/projects', payload);
}

export function updateProject(projectId: number, payload: ProjectPayload): Promise<Project> {
  return http.put(`/projects/${projectId}`, payload);
}

export function deleteProject(projectId: number): Promise<void> {
  return http.delete(`/projects/${projectId}`);
}

export function getProject(projectId: number): Promise<Project> {
  return http.get(`/projects/${projectId}`);
}

export function getProjectOverview(projectId: number): Promise<ProjectOverview> {
  return http.get(`/projects/${projectId}/overview`);
}
