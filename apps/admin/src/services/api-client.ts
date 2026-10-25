import type { HealthResponse } from '@yonababy/shared';
import { getPublicApiBaseUrl } from '@/config/public-env';

export async function fetchHealth(): Promise<HealthResponse> {
  const baseUrl = getPublicApiBaseUrl();
  if (!baseUrl) {
    throw new Error('NEXT_PUBLIC_API_URL tanımlı değil.');
  }

  const response = await fetch(`${baseUrl}/api/v1/health`);
  if (!response.ok) {
    throw new Error('API sağlık kontrolü başarısız.');
  }

  return (await response.json()) as HealthResponse;
}
