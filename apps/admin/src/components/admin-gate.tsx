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
    if (token && pathname === '/login') {
      router.replace('/');
    }
  }, [pathname, router]);

  if (signedIn !== true) {
    return <div className="login-screen">{pathname === '/login' && signedIn === false ? children : null}</div>;
  }

  if (pathname === '/login') {
    return null;
  }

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
