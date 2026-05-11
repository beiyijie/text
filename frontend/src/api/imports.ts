import { http } from './http';

export interface ImportResult {
  moduleCount: number;
  endpointCount: number;
}

export function importOpenApiFile(projectId: number, file: File): Promise<ImportResult> {
  const form = new FormData();
  form.append('file', file);
  return http.post(`/projects/${projectId}/imports/file`, form, {
    headers: { 'Content-Type': 'multipart/form-data' },
  });
}

export function importOpenApiUrl(projectId: number, payload: { name: string; url: string; headersJson?: string }): Promise<ImportResult> {
  return http.post(`/projects/${projectId}/imports/url`, payload);
}
