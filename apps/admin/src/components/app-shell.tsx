import type { ReactNode } from 'react';
import { AdminNav } from './admin-nav';

export function AppShell({ children }: { children: ReactNode }) {
  return (
    <div className="shell">
      <aside className="sidebar">
        <p className="brand">yonababy</p>
        <p className="brand-note">Yönetim</p>
        <nav aria-label="Yönetim">
          <AdminNav />
        </nav>
      </aside>
      <main className="content">{children}</main>
    </div>
  );
}
