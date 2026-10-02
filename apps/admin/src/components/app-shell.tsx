import Link from 'next/link';
import type { ReactNode } from 'react';

const items = [
  { href: '/', label: 'Genel bakış' },
  { href: '/deletion-requests', label: 'Silme talepleri' },
];

export function AppShell({ children }: { children: ReactNode }) {
  return (
    <div className="shell">
      <aside className="sidebar">
        <p className="brand">yonababy</p>
        <nav aria-label="Yönetim">
          <ul>
            {items.map((item) => (
              <li key={item.href}>
                <Link href={item.href}>{item.label}</Link>
              </li>
            ))}
          </ul>
        </nav>
      </aside>
      <main className="content">{children}</main>
    </div>
  );
}
