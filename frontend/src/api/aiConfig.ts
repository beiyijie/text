import { http } from './http';

export interface AiConfig {
  id: number;
  enabled: boolean;
  provider: string;
  baseUrl: string;
  hasApiKey: boolean;
  model: string;
}

export interface AiConfigPayload {
  enabled: boolean;
  provider: string;
  baseUrl: string;
  apiKey?: string;
  model: string;
}

export function getAiConfig(): Promise<AiConfig> {
  return http.get('/ai-config');
}

export function saveAiConfig(payload: AiConfigPayload): Promise<AiConfig> {
  return http.put('/ai-config', payload);
}
