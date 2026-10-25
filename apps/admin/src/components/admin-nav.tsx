'use client';

import Link from 'next/link';
import { useEffect, useState } from 'react';
import { usePathname, useSearchParams } from 'next/navigation';
import { adminRequest } from '@/features/content/content-api';
import { isCurrent, navigation, type AdminSession } from '@/components/admin-routes';

export function AdminSidebar({
  collapsed,
  onToggle,
  onNavigate,
}: {
  collapsed: boolean;
  onToggle: () => void;
  onNavigate: () => void;
}) {
  const pathname = usePathname();
  const search = useSearchParams().toString();
  const [session, setSession] = useState<AdminSession>({ superAdmin: false, permissions: [] });

  useEffect(() => {
    adminRequest<AdminSession>('/admin/access/session')
      .then(setSession)
      .catch(() => setSession({ superAdmin: false, permissions: [] }));
  }, [pathname]);

  const items = navigation(session);
  const groups = [...new Set(items.map((item) => item.group))];

  return (
    <aside className="sidebar" data-collapsed={collapsed ? 'true' : 'false'}>
      <div className="brand-row">
        <p className="brand">NUR</p>
        <button type="button" className="icon-button" aria-pressed={collapsed} aria-label={collapsed ? 'Menüyü genişlet' : 'Menüyü daralt'} onClick={onToggle}>
          {collapsed ? '›' : '‹'}
        </button>
      </div>
      <nav aria-label="Yönetim">
        {groups.map((group) => (
          <div key={group} className="nav-group">
            <p className="nav-group-title">{group}</p>
            <ul>
              {items.filter((item) => item.group === group).map((item) => (
                <li key={item.href}>
                  <Link
                    href={item.href}
                    aria-current={isCurrent(pathname, search, item.href) ? 'page' : undefined}
                    title={item.label}
                    onClick={onNavigate}
                  >
                    <span className="nav-mark" aria-hidden="true">{item.label.slice(0, 1)}</span>
                    <span className="nav-label">{item.label}</span>
                  </Link>
                </li>
              ))}
            </ul>
          </div>
        ))}
      </nav>
    </aside>
  );
}
