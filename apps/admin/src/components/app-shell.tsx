import type { ReactNode } from 'react';
import { AdminGate } from './admin-gate';

export function AppShell({ children }: { children: ReactNode }) {
  return <AdminGate>{children}</AdminGate>;
}
