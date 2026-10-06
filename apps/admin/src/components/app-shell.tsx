import type { ReactNode } from 'react';
import { AdminGate } from './admin-gate';

export function AppShell({ children }: { children: ReactNode }) {
  return (
    <div className="shell">
      <AdminGate>{children}</AdminGate>
    </div>
  );
}
