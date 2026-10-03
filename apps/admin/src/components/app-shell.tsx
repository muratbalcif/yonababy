import Link from 'next/link';
import type { ReactNode } from 'react';
import { AdminNav } from './admin-nav';

const items = [
  { href: '/', label: 'Genel bakış' },
  { href: '/content', label: 'Haftalık gelişim' },
  { href: '/content/daily', label: 'Günlük içerik' },
  { href: '/content/spirit', label: 'Manevi yolculuk' },
  { href: '/deletion-requests', label: 'Silme talepleri' },
  { href: '/login', label: 'Giriş' },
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
          <AdminNav />
        </nav>
      </aside>
      <main className="content">{children}</main>
    </div>
  );
}
