'use client';

import { ErrorState } from '@/components/error-state';

export default function RouteError({ reset }: { error: Error; reset: () => void }) {
  return <ErrorState title="Bir sorun oluştu" message="Bu sayfa yüklenemedi." onRetry={reset} />;
}
