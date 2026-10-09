'use client';

import { Suspense, useEffect, useState, type ReactNode } from 'react';
import { usePathname, useRouter } from 'next/navigation';
import { AdminHeader } from '@/components/admin-header';
import { AdminSidebar } from '@/components/admin-nav';
import { ToastProvider } from '@/components/ui/toast';
import { readAdminToken } from '@/features/content/content-api';
import { isPublicSite } from '@/site/site-config';

export function AdminGate({ children }: { children: ReactNode }) {
  const pathname = usePathname();
  const router = useRouter();
  const [signedIn, setSignedIn] = useState<boolean | null>(null);
  const [collapsed, setCollapsed] = useState(false);
  const [navPath, setNavPath] = useState<string | null>(null);
  const navOpen = navPath === pathname;

  useEffect(() => {
    if (isPublicSite(pathname)) {
      return;
    }
    const token = Boolean(readAdminToken());
    // sessionStorage is outside React; the gate has to read it after mount.
    // eslint-disable-next-line react-hooks/set-state-in-effect
    setSignedIn(token);
    if (!token && pathname !== '/login') {
      router.replace('/login');
    }
    if (token && pathname === '/login') {
      router.replace('/');
    }
  }, [pathname, router]);

  if (isPublicSite(pathname)) {
    return children;
  }

  if (signedIn !== true) {
    return <div className="login-screen">{pathname === '/login' && signedIn === false ? children : null}</div>;
  }

  if (pathname === '/login') {
    return null;
  }

  return (
    <ToastProvider>
      <div className={`shell${collapsed ? ' is-collapsed' : ''}${navOpen ? ' is-nav-open' : ''}`}>
        <Suspense fallback={<aside className="sidebar" />}>
          <AdminSidebar collapsed={collapsed} onToggle={() => setCollapsed((value) => !value)} onNavigate={() => setNavPath(null)} />
        </Suspense>
        <div className="workspace">
          <Suspense fallback={<header className="topbar" />}>
            <AdminHeader onMenu={() => setNavPath(pathname)} />
          </Suspense>
          <main className="content">{children}</main>
        </div>
        {navOpen ? <button type="button" className="nav-scrim" aria-label="Menüyü kapat" onClick={() => setNavPath(null)} /> : null}
      </div>
    </ToastProvider>
  );
}
