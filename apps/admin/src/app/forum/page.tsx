'use client';

import { useEffect, useState } from 'react';
import { adminRequest } from '@/features/content/content-api';

type Report = { id: string; targetType: string; targetId: string; reason: string; note: string | null; status: string };
type Tab = 'overview' | 'reports' | 'hidden' | 'categories' | 'history';

export default function ForumAdminPage() {
  const [tab, setTab] = useState<Tab>('overview');
  const [message, setMessage] = useState('');
  const [overview, setOverview] = useState<{ openReports: number; hiddenTopics: number; hiddenReplies: number; categories: number } | null>(null);
  const [reports, setReports] = useState<Report[]>([]);
  const [selected, setSelected] = useState<Report | null>(null);
  const [reason, setReason] = useState('');
  const [hidden, setHidden] = useState<Array<{ id: string; title?: string; topicId?: string; status: string }>>([]);
  const [categories, setCategories] = useState<Array<{ id: string; name: string; active: boolean; sortOrder: number }>>([]);
  const [history, setHistory] = useState<Array<{ action: string; note: string; createdAt: string }>>([]);
  const [categoryName, setCategoryName] = useState('');

  useEffect(() => {
    adminRequest<typeof overview>('/forum/admin/overview').then(setOverview).catch((error: Error) => setMessage(error.message));
  }, []);

  async function load(next: Tab) {
    setTab(next);
    setMessage('');
    setSelected(null);
    if (next === 'reports') {
      const body = await adminRequest<{ items: Report[] }>('/forum/admin/reports');
      setReports(body.items);
    }
    if (next === 'hidden') {
      const topics = await adminRequest<{ items: Array<{ id: string; title: string; status: string }> }>('/forum/admin/topics');
      const replies = await adminRequest<{ items: Array<{ id: string; topicId: string; status: string }> }>('/forum/admin/replies');
      setHidden([...topics.items, ...replies.items]);
    }
    if (next === 'categories') {
      const body = await adminRequest<{ categories: Array<{ id: string; name: string; active: boolean; sortOrder: number }> }>('/forum/admin/categories');
      setCategories(body.categories);
    }
    if (next === 'history') {
      const body = await adminRequest<{ items: Array<{ action: string; note: string; createdAt: string }> }>('/forum/admin/history');
      setHistory(body.items);
    }
  }

  async function act(path: string, body?: unknown) {
    setMessage('');
    try {
      await adminRequest(path, { method: 'POST', body: JSON.stringify(body ?? {}) });
      setReason('');
      if (selected) {
        setSelected(await adminRequest<Report>(`/forum/admin/reports/${selected.id}`));
      }
      await load(tab);
    } catch (error) {
      setMessage(error instanceof Error ? error.message : 'İşlem tamamlanamadı.');
    }
  }

  return (
    <section className="stack">
      <h1>Forum moderasyonu</h1>
      <p>Menü yetkiye göre gizlenir. Her işlem sunucuda yeniden kontrol edilir.</p>
      {message ? <p>{message}</p> : null}
      <div>
        {(['overview', 'reports', 'hidden', 'categories', 'history'] as Tab[]).map((item) => (
          <button key={item} type="button" onClick={() => void load(item)}>{item}</button>
        ))}
      </div>
      {tab === 'overview' && overview ? (
        <p>Açık şikâyet {overview.openReports}. Gizli konu {overview.hiddenTopics}. Gizli yanıt {overview.hiddenReplies}. Kategori {overview.categories}.</p>
      ) : null}
      {tab === 'reports' ? (
        <ul>
          {reports.map((item) => (
            <li key={item.id}>
              <button type="button" onClick={() => setSelected(item)}>{item.reason} · {item.status}</button>
            </li>
          ))}
        </ul>
      ) : null}
      {selected ? (
        <article>
          <h2>Şikâyet</h2>
          <p>{selected.targetType} {selected.targetId}</p>
          <p>{selected.note ?? 'Not yok.'}</p>
          <input value={reason} onChange={(event) => setReason(event.target.value)} placeholder="Gerekçe" />
          <button type="button" onClick={() => void act(`/forum/admin/reports/${selected.id}/start`)}>İşleme al</button>
          <button type="button" onClick={() => void act(`/forum/admin/reports/${selected.id}/resolve`, { reason })}>Sonuçlandır</button>
          <button type="button" onClick={() => void act(`/forum/admin/reports/${selected.id}/reject`, { reason })}>Reddet</button>
          <button type="button" onClick={() => void act(`/forum/admin/topics/${selected.targetId}/hide`, { reason })}>Konuyu gizle</button>
          <button type="button" onClick={() => void act(`/forum/admin/topics/${selected.targetId}/restore`, { reason })}>Konuyu aç</button>
        </article>
      ) : null}
      {tab === 'hidden' ? <ul>{hidden.map((item) => <li key={item.id}>{item.title ?? item.topicId} · {item.status}</li>)}</ul> : null}
      {tab === 'categories' ? (
        <form className="stack" onSubmit={(event) => { event.preventDefault(); void act('/forum/admin/categories', { name: categoryName }); }}>
          <ul>{categories.map((item) => <li key={item.id}>{item.name} · {item.active ? 'açık' : 'kapalı'} · {item.sortOrder}</li>)}</ul>
          <input value={categoryName} onChange={(event) => setCategoryName(event.target.value)} placeholder="Kategori adı" />
          <button type="submit">Kategori ekle</button>
        </form>
      ) : null}
      {tab === 'history' ? <ul>{history.map((item) => <li key={`${item.createdAt}-${item.action}`}>{item.action} · {item.note}</li>)}</ul> : null}
    </section>
  );
}
