import { http } from './http';

export interface TestCase {
  id: number;
  apiId: number;
  name: string;
  caseType: string;
  priority: string;
  enabled: boolean;
  requestHeadersJson: string;
  requestParamsJson: string;
  requestBodyJson: string;
  expectedStatus: number;
  assertRulesJson: string;
  description?: string;
}

export type TestCasePayload = Omit<TestCase, 'id' | 'apiId'>;

export function listCases(apiId: number): Promise<TestCase[]> {
  return http.get(`/endpoints/${apiId}/cases`);
}

export function createCase(apiId: number, payload: TestCasePayload): Promise<TestCase> {
  return http.post(`/endpoints/${apiId}/cases`, payload);
}

export function updateCase(caseId: number, payload: TestCasePayload): Promise<TestCase> {
  return http.put(`/cases/${caseId}`, payload);
}

export function copyCase(caseId: number): Promise<TestCase> {
  return http.post(`/cases/${caseId}/copy`);
}

export function setCaseEnabled(caseId: number, enabled: boolean): Promise<TestCase> {
  return http.patch(`/cases/${caseId}/enabled`, undefined, { params: { enabled } });
}

export function deleteCase(caseId: number): Promise<void> {
  return http.delete(`/cases/${caseId}`);
}
