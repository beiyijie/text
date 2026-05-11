import { http } from './http';
import type { TestCase } from './testCases';

export interface CaseDraft {
  name: string;
  caseType: string;
  priority: string;
  requestHeadersJson: string;
  requestParamsJson: string;
  requestBodyJson: string;
  expectedStatus: number;
  assertRulesJson: string;
  description?: string;
}

export interface CaseGenerationResponse {
  source: string;
  drafts: CaseDraft[];
}

export function generateCases(apiId: number): Promise<CaseGenerationResponse> {
  return http.post(`/endpoints/${apiId}/case-generations`, undefined, { timeout: 120000 });
}

export function saveGeneratedCases(apiId: number, drafts: CaseDraft[]): Promise<TestCase[]> {
  return http.post(`/endpoints/${apiId}/case-generations/save`, { drafts });
}
