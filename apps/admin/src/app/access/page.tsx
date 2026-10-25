'use client';

import { useEffect, useState, type FormEvent } from 'react';
import { adminRequest } from '@/features/content/content-api';

type Role = { key: string; name: string; system: boolean; permissions: string[] };
type Session = { superAdmin: boolean; permissions: string[] };

export default function AccessPage() {
  const [session, setSession] = useState<Session>({ superAdmin: false, permissions: [] });
  const [roles, setRoles] = useState<Role[]>([]);
  const [userId, setUserId] = useState('');
  const [roleKey, setRoleKey] = useState('forum-viewer');
  const [reason, setReason] = useState('');
  const [message, setMessage] = useState('');
  const [history, setHistory] = useState<Array<{ action: string; note: string; createdAt: string }>>([]);

  useEffect(() => {
    adminRequest<Session>('/admin/access/session')
      .then(async (next) => {
        setSession(next);
        if (next.permissions.includes('permissions.manage')) {
          const body = await adminRequest<{ roles: Role[] }>('/admin/access/roles');
          setRoles(body.roles);
          const past = await adminRequest<{ items: Array<{ action: string; note: string; createdAt: string }> }>('/admin/access/history');
          setHistory(past.items);
        }
      })
      .catch((error: Error) => setMessage(error.message));
  }, []);

  async function submit(event: FormEvent, path: string, method: 'POST' | 'DELETE') {
    event.preventDefault();
    setMessage('');
    try {
      await adminRequest(path, { method, body: JSON.stringify({ roleKey, reason }) });
      setMessage('Kaydedildi.');
    } catch (error) {
      setMessage(error instanceof Error ? error.message : 'İşlem tamamlanamadı.');
    }
  }

  if (!session.permissions.includes('permissions.manage') && !session.superAdmin) {
    return <section><h1>Roller ve yetkiler</h1><p>Bu ekran için yetkin yok.</p></section>;
  }

  return (
    <section className="stack">
      <h1>Roller ve yetkiler</h1>
      <ul className="records">
        {roles.map((role) => (
          <li key={role.key}>{role.name} · {role.system ? 'sistem rolü, izin satırı yok' : role.permissions.join(', ')}</li>
        ))}
      </ul>
      <form className="stack" onSubmit={(event) => void submit(event, `/admin/access/users/${userId}/roles`, 'POST')}>
        <h2>Rol ata</h2>
        <input value={userId} onChange={(event) => setUserId(event.target.value)} placeholder="Kullanıcı kimliği" />
        <input value={roleKey} onChange={(event) => setRoleKey(event.target.value)} placeholder="Rol anahtarı" />
        <input value={reason} onChange={(event) => setReason(event.target.value)} placeholder="Gerekçe" />
        <button type="submit">Ata</button>
      </form>
      <form className="stack" onSubmit={(event) => void submit(event, `/admin/access/users/${userId}/roles/${roleKey}`, 'DELETE')}>
        <h2>Rol kaldır</h2>
        <button type="submit">Kaldır</button>
      </form>
      <form className="stack" onSubmit={(event) => {
        event.preventDefault();
        void adminRequest(`/admin/account-deletions/${userId}/complete`, { method: 'POST', body: JSON.stringify({ reason }) })
          .then(() => setMessage('Forum kimliği anonimleştirildi. Konular duruyor.'))
          .catch((error: Error) => setMessage(error.message));
      }}>
        <h2>Hesap anonimleştirme</h2>
        <p>Forum konu ve yanıtları silinmez. Rumuz ve görünen ad “Eski üye” olur.</p>
        <button type="submit">Anonimleştir</button>
      </form>
      {session.superAdmin ? (
        <article id="super-admin">
          <h2>Super-admin</h2>
          <p>İlk kurulum halka açık kayıttan yapılmaz. Komut ACCESS_BOOTSTRAP=confirm ve SUPER_ADMIN_EMAIL ister. 5432 kapısındaki veritabanı reddedilir. Devir bu formdan, gerekçeyle ve denetim kaydıyla yapılır. Son super-admin ve kendi rolünü kaldırma sunucuda durur.</p>
        </article>
      ) : null}
      <h2>Geçmiş</h2>
      <ul className="records">{history.map((item) => <li key={`${item.createdAt}-${item.action}`}>{item.action} · {item.note}</li>)}</ul>
      {message ? <p className="status">{message}</p> : null}
    </section>
  );
}
