import { http } from './http';

export interface PerformanceError {
  errorMessage: string;
  count: number;
}

export interface PerformanceTest {
  id: number;
  projectId: number;
  apiId: number;
  envId: number;
  caseId?: number;
  status: string;
  concurrency: number;
  durationSeconds: number;
  totalRequests: number;
  successRequests: number;
  failedRequests: number;
  qps: number;
  avgResponseTimeMs: number;
  minResponseTimeMs: number;
  maxResponseTimeMs: number;
  p95ResponseTimeMs: number;
  startedAt?: string;
  finishedAt?: string;
  errors: PerformanceError[];
}

export interface PerformanceTestPayload {
  envId: number;
  caseId?: number;
  concurrency: number;
  durationSeconds: number;
}

export function runEndpointPerformanceTest(apiId: number, payload: PerformanceTestPayload): Promise<PerformanceTest> {
  return http.post(`/endpoints/${apiId}/performance-tests`, payload, { timeout: (payload.durationSeconds + 30) * 1000 });
}

export function listEndpointPerformanceTests(apiId: number): Promise<PerformanceTest[]> {
  return http.get(`/endpoints/${apiId}/performance-tests`);
}
