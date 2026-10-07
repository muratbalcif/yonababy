'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { usePathname } from 'next/navigation';
import { adminRequest } from '@/features/content/content-api';

type Session = { superAdmin: boolean; permissions: string[] };

const base = [
  { href: '/', label: 'Genel bakış' },
  { href: '/content', label: 'Haftalık gelişim' },
  { href: '/content/daily', label: 'Günlük içerik' },
  { href: '/content/spirit', label: 'Manevi yolculuk' },
  { href: '/content/baby-names', label: 'Bebek isimleri' },
  { href: '/deletion-requests', label: 'Silme talepleri' },
];

export function AdminNav() {
  const pathname = usePathname();
  const [session, setSession] = useState<Session>({ superAdmin: false, permissions: [] });

  useEffect(() => {
    adminRequest<Session>('/admin/access/session')
      .then(setSession)
      .catch(() => setSession({ superAdmin: false, permissions: [] }));
  }, [pathname]);

  const extra = [
    session.permissions.includes('forum.view') ? { href: '/forum', label: 'Forum' } : null,
    session.permissions.includes('notifications.config.view') ? { href: '/notifications', label: 'Bildirimler' } : null,
    session.permissions.includes('permissions.manage') ? { href: '/access', label: 'Roller ve yetkiler' } : null,
    session.superAdmin ? { href: '/access#super-admin', label: 'Super-admin' } : null,
  ].filter((item) => item !== null);

  return (
    <ul>
      {[...base, ...extra].map((item) => (
        <li key={item.href}>
          <Link href={item.href} aria-current={current(pathname, item.href) ? 'page' : undefined}>
            {item.label}
          </Link>
        </li>
      ))}
    </ul>
  );
}

function current(pathname: string, href: string): boolean {
  if (href.includes('#')) {
    return false;
  }
  if (href === '/') {
    return pathname === '/';
  }
  if (href === '/content') {
    return pathname === '/content' || /^\/content\/\d+$/.test(pathname);
  }
  return pathname === href || pathname.startsWith(`${href}/`);
}
