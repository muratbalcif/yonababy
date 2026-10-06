'use client';

import { useEffect, useState, type ReactNode } from 'react';
import { usePathname, useRouter } from 'next/navigation';
import { AdminNav } from '@/components/admin-nav';
import { readAdminToken } from '@/features/content/content-api';

export function AdminGate({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const [signedIn, setSignedIn] = useState<boolean | null>(null);

  useEffect(() => {
    const token = Boolean(readAdminToken());
    setSignedIn(token);
    if (!token && pathname !== '/login') {
      router.replace('/login');
    }
  }, [pathname, router]);

  const login = pathname === '/login';
  const showPage = login || signedIn === true;

  return (
    <>
      <aside className="sidebar">
        <p className="brand">yonababy</p>
        <p className="brand-note">Yönetim</p>
        {signedIn ? (
          <nav aria-label="Yönetim">
            <AdminNav />
          </nav>
        ) : null}
      </aside>
      <main className="content">{showPage ? children : null}</main>
    </>
  );
}
