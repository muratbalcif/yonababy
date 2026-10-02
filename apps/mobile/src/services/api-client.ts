import type { HealthResponse } from '@yonababy/shared';
import { getApiBaseUrl } from '@/config/env';

export async function fetchHealth(): Promise<HealthResponse> {
  const response = await fetch(`${getApiBaseUrl()}/api/v1/health`);
  if (!response.ok) {
    throw new Error('API health check failed');
  }
  return (await response.json()) as HealthResponse;
}
