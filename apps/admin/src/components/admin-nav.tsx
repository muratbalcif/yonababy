'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { adminRequest } from '@/features/content/content-api';

type Session = { superAdmin: boolean; permissions: string[] };

export function AdminNav() {
  const [session, setSession] = useState<Session>({ superAdmin: false, permissions: [] });

  useEffect(() => {
    adminRequest<Session>('/admin/access/session')
      .then(setSession)
      .catch(() => setSession({ superAdmin: false, permissions: [] }));
  }, []);

  const items = [
    session.permissions.includes('forum.view') ? { href: '/forum', label: 'Forum' } : null,
    session.permissions.includes('permissions.manage') ? { href: '/access', label: 'Roller ve yetkiler' } : null,
    session.superAdmin ? { href: '/access#super-admin', label: 'Super-admin' } : null,
  ].filter((item) => item !== null);

  if (items.length === 0) {
    return null;
  }

  return (
    <ul>
      {items.map((item) => (
        <li key={item.href}>
          <Link href={item.href}>{item.label}</Link>
        </li>
      ))}
    </ul>
  );
}
