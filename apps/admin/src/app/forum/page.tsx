'use client';

import { useEffect, useRef, useState } from 'react';
import { adminRequest, describeAdminError } from '@/features/content/content-api';

type Report = { id: string; targetType: string; targetId: string; reason: string; note: string | null; status: string };
type Tab = 'overview' | 'reports' | 'hidden' | 'categories' | 'history';
type Phase = 'loading' | 'ready' | 'error';

export default function ForumAdminPage() {
  const [tab, setTab] = useState<Tab>('overview');
  const [phase, setPhase] = useState<Phase>('loading');
  const [message, setMessage] = useState('');
  const [overview, setOverview] = useState<{ openReports: number; hiddenTopics: number; hiddenReplies: number; categories: number } | null>(null);
  const [reports, setReports] = useState<Report[]>([]);
  const [selected, setSelected] = useState<Report | null>(null);
  const [reason, setReason] = useState('');
  const [hidden, setHidden] = useState<Array<{ id: string; title?: string; topicId?: string; status: string }>>([]);
  const [categories, setCategories] = useState<Array<{ id: string; name: string; active: boolean; sortOrder: number }>>([]);
  const [history, setHistory] = useState<Array<{ action: string; note: string; createdAt: string }>>([]);
  const [categoryName, setCategoryName] = useState('');
  const requestId = useRef(0);

  useEffect(() => {
    void load('overview');
  }, []);

  async function load(next: Tab) {
    const id = ++requestId.current;
    setTab(next);
    setPhase('loading');
    setSelected(null);
    try {
      if (next === 'overview') {
        const body = await adminRequest<{ openReports: number; hiddenTopics: number; hiddenReplies: number; categories: number }>('/forum/admin/overview');
        if (id !== requestId.current) return;
        setOverview(body);
      }
      if (next === 'reports') {
        const body = await adminRequest<{ items: Report[] }>('/forum/admin/reports');
        if (id !== requestId.current) return;
        setReports(body.items);
      }
      if (next === 'hidden') {
        const topics = await adminRequest<{ items: Array<{ id: string; title: string; status: string }> }>('/forum/admin/topics');
        const replies = await adminRequest<{ items: Array<{ id: string; topicId: string; status: string }> }>('/forum/admin/replies');
        if (id !== requestId.current) return;
        setHidden([...topics.items, ...replies.items]);
      }
      if (next === 'categories') {
        const body = await adminRequest<{ categories: Array<{ id: string; name: string; active: boolean; sortOrder: number }> }>('/forum/admin/categories');
        if (id !== requestId.current) return;
        setCategories(body.categories);
      }
      if (next === 'history') {
        const body = await adminRequest<{ items: Array<{ action: string; note: string; createdAt: string }> }>('/forum/admin/history');
        if (id !== requestId.current) return;
        setHistory(body.items);
      }
      setPhase('ready');
      setMessage('');
    } catch (error) {
      if (id !== requestId.current) return;
      setPhase('error');
      setMessage(describeAdminError(error));
      setOverview(null);
      setReports([]);
      setHidden([]);
      setCategories([]);
      setHistory([]);
      setSelected(null);
    }
  }

  async function openReport(item: Report) {
    try {
      setSelected(await adminRequest<Report>(`/forum/admin/reports/${item.id}`));
    } catch (error) {
      setSelected(null);
      setPhase('error');
      setMessage(describeAdminError(error));
    }
  }

  async function act(path: string, body?: unknown) {
    try {
      await adminRequest(path, { method: 'POST', body: JSON.stringify(body ?? {}) });
      setReason('');
      if (selected) {
        setSelected(await adminRequest<Report>(`/forum/admin/reports/${selected.id}`));
      }
    } catch (error) {
      setPhase('error');
      setMessage(describeAdminError(error));
      setSelected(null);
      return;
    }
    await load(tab);
  }

  const empty = phase === 'ready' && (
    (tab === 'reports' && reports.length === 0)
    || (tab === 'hidden' && hidden.length === 0)
    || (tab === 'categories' && categories.length === 0)
    || (tab === 'history' && history.length === 0)
  );

  return (
    <section className="stack">
      <h1>Forum moderasyonu</h1>
      <p>Menü yetkiye göre gizlenir. Her işlem sunucuda yeniden kontrol edilir.</p>
      {phase === 'loading' ? <p>Yükleniyor.</p> : null}
      {phase === 'error' ? <p>{message}</p> : null}
      <div>
        {(['overview', 'reports', 'hidden', 'categories', 'history'] as Tab[]).map((item) => (
          <button key={item} type="button" onClick={() => void load(item)}>{item}</button>
        ))}
      </div>
      {phase === 'ready' && tab === 'overview' && overview ? (
        <p>Açık şikâyet {overview.openReports}. Gizli konu {overview.hiddenTopics}. Gizli yanıt {overview.hiddenReplies}. Kategori {overview.categories}.</p>
      ) : null}
      {phase === 'ready' && tab === 'reports' ? (
        <ul>
          {reports.map((item) => (
            <li key={item.id}>
              <button type="button" onClick={() => void openReport(item)}>{item.reason} · {item.status}</button>
            </li>
          ))}
        </ul>
      ) : null}
      {phase === 'ready' && selected ? (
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
          {selected.targetType === 'topic' ? (
            <>
              <button type="button" onClick={() => void act(`/forum/admin/topics/${selected.targetId}/pin`)}>Sabitle</button>
              <button type="button" onClick={() => void act(`/forum/admin/topics/${selected.targetId}/unpin`)}>Sabitlemeyi kaldır</button>
              <button type="button" onClick={() => void act(`/forum/admin/topics/${selected.targetId}/resolve`)}>Çözüldü işaretle</button>
              <button type="button" onClick={() => void act(`/forum/admin/topics/${selected.targetId}/reopen`)}>Çözüldü işaretini kaldır</button>
            </>
          ) : null}
        </article>
      ) : null}
      {phase === 'ready' && tab === 'hidden' ? <ul>{hidden.map((item) => <li key={item.id}>{item.title ?? item.topicId} · {item.status}</li>)}</ul> : null}
      {phase === 'ready' && tab === 'categories' ? (
        <form className="stack" onSubmit={(event) => { event.preventDefault(); void act('/forum/admin/categories', { name: categoryName }); }}>
          <ul>{categories.map((item) => <li key={item.id}>{item.name} · {item.active ? 'açık' : 'kapalı'} · {item.sortOrder}</li>)}</ul>
          <input value={categoryName} onChange={(event) => setCategoryName(event.target.value)} placeholder="Kategori adı" />
          <button type="submit">Kategori ekle</button>
        </form>
      ) : null}
      {phase === 'ready' && tab === 'history' ? <ul>{history.map((item) => <li key={`${item.createdAt}-${item.action}`}>{item.action} · {item.note}</li>)}</ul> : null}
      {empty ? <p>Kayıt yok.</p> : null}
    </section>
  );
}
