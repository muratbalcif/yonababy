'use client';

import Link from 'next/link';
import { useEffect, useRef, useState } from 'react';
import { usePathname, useRouter, useSearchParams } from 'next/navigation';
import { clearAdminToken, adminRequest } from '@/features/content/content-api';
import { crumbs, navigation, type AdminSession } from '@/components/admin-routes';

export function AdminHeader({ onMenu }: { onMenu: () => void }) {
  const pathname = usePathname();
  const router = useRouter();
  const search = useSearchParams().toString();
  const [session, setSession] = useState<AdminSession>({ superAdmin: false, permissions: [] });
  const [query, setQuery] = useState('');
  const [menu, setMenu] = useState(false);
  const account = useRef<HTMLDivElement>(null);
  const trail = crumbs(pathname, search);
  const notes = session.permissions.some((item) => item.startsWith('notifications.') || item === 'content.publish');
  const matches = query.trim().length < 2
    ? []
    : navigation(session).filter((item) => item.label.toLocaleLowerCase('tr').includes(query.trim().toLocaleLowerCase('tr')));

  useEffect(() => {
    adminRequest<AdminSession>('/admin/access/session')
      .then(setSession)
      .catch(() => setSession({ superAdmin: false, permissions: [] }));
  }, [pathname]);

  useEffect(() => {
    function onPointer(event: MouseEvent) {
      if (!account.current?.contains(event.target as Node)) {
        setMenu(false);
      }
    }
    function onKey(event: KeyboardEvent) {
      if (event.key === 'Escape') {
        setMenu(false);
        setQuery('');
      }
    }
    document.addEventListener('mousedown', onPointer);
    document.addEventListener('keydown', onKey);
    return () => {
      document.removeEventListener('mousedown', onPointer);
      document.removeEventListener('keydown', onKey);
    };
  }, []);

  function logout() {
    clearAdminToken();
    router.replace('/login');
  }

  return (
    <header className="topbar">
      <button type="button" className="icon-button menu-button" aria-label="Menüyü aç" onClick={onMenu}>Menü</button>
      <nav className="crumbs" aria-label="Konum">
        {trail.map((item, index) => (
          <span key={item.href}>
            {index > 0 ? <span aria-hidden="true"> / </span> : null}
            <Link href={item.href}>{item.label}</Link>
          </span>
        ))}
      </nav>
      <div className="search">
        <label className="sr-only" htmlFor="admin-search">Sayfalarda ara</label>
        <input
          id="admin-search"
          value={query}
          placeholder="Sayfalarda ara"
          onChange={(event) => setQuery(event.target.value)}
          role="combobox"
          aria-expanded={matches.length > 0}
          aria-controls="admin-search-list"
        />
        {matches.length > 0 ? (
          <ul id="admin-search-list" role="listbox">
            {matches.map((item) => (
              <li key={item.href} role="option" aria-selected="false">
                <Link href={item.href} onClick={() => setQuery('')}>{item.group} · {item.label}</Link>
              </li>
            ))}
          </ul>
        ) : null}
      </div>
      {notes ? <Link className="icon-button" href="/notifications" aria-label="Bildirimler">Bildirim</Link> : null}
      <div className="account" ref={account}>
        <button type="button" className="account-button" aria-expanded={menu} aria-haspopup="menu" onClick={() => setMenu((open) => !open)}>
          <span className="avatar" aria-hidden="true">Y</span>
          <span>
            <strong>Yönetici</strong>
            <small>{session.superAdmin ? 'Super-admin' : 'Personel'}</small>
          </span>
        </button>
        {menu ? (
          <div className="account-menu" role="menu">
            <button type="button" role="menuitem" onClick={logout}>Çıkış</button>
          </div>
        ) : null}
      </div>
    </header>
  );
}
