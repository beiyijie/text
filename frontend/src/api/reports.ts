import { http } from './http';

export interface RunSummary {
  id: number;
  projectId: number;
  envId: number;
  runType: string;
  targetId: number;
  status: string;
  total: number;
  passed: number;
  failed: number;
  passRate: number;
  startedAt?: string;
  finishedAt?: string;
}

export interface TestResult {
  id: number;
  caseId: number;
  apiId: number;
  requestUrl: string;
  requestMethod: string;
  requestHeadersJson: string;
  requestBody: string;
  responseStatus: number;
  responseBody: string;
  responseTimeMs: number;
  assertResult: string;
  failReason?: string;
}

export interface RunReport {
  run: RunSummary;
  total: number;
  passed: number;
  failed: number;
  passRate: number;
  results: TestResult[];
  failures: TestResult[];
}

export interface ProjectReport {
  projectId: number;
  recentRuns: number;
  totalCases: number;
  passed: number;
  failed: number;
  passRate: number;
  recentFailures: TestResult[];
  slowestResults: TestResult[];
}

export function listRuns(projectId: number): Promise<RunSummary[]> {
  return http.get(`/projects/${projectId}/runs`);
}

export function getRunReport(runId: number): Promise<RunReport> {
  return http.get(`/runs/${runId}`);
}

export function getProjectReport(projectId: number): Promise<ProjectReport> {
  return http.get(`/projects/${projectId}/reports/overview`);
}
