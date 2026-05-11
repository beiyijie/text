import { http } from './http';

export interface ExecutionResult {
  runId: number;
  status: string;
  total: number;
  passed: number;
  failed: number;
  passRate: number;
}

export function executeCase(caseId: number, envId: number): Promise<ExecutionResult> {
  return http.post(`/cases/${caseId}/execute`, { envId });
}

export function executeEndpoint(apiId: number, envId: number): Promise<ExecutionResult> {
  return http.post(`/endpoints/${apiId}/execute`, { envId });
}
