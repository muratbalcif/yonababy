'use client';

import { useEffect, useRef, useState } from 'react';
import { adminRequest, describeAdminError } from '@/features/content/content-api';
import { ForumCatalog } from './catalog';
import { ForumQuestions } from './questions';
import './forum.css';

type Report = { id: string; targetType: string; targetId: string; reason: string; note: string | null; status: string };
type Tab = 'topics' | 'reports' | 'hidden' | 'categories' | 'questions' | 'history';

const forumTabs: Array<{ id: Tab; label: string }> = [
  { id: 'topics', label: 'Konular' },
  { id: 'reports', label: 'Şikâyetler' },
  { id: 'hidden', label: 'Gizlenenler' },
  { id: 'categories', label: 'Kategoriler' },
  { id: 'questions', label: 'Hazır sorular' },
  { id: 'history', label: 'Geçmiş' },
];
type Phase = 'loading' | 'ready' | 'error';
type Target = { targetType: string; targetId: string };

const targetPath = (item: Target) => `/forum/admin/${item.targetType === 'reply' ? 'replies' : 'topics'}/${item.targetId}`;
const targetName = (item: Target) => (item.targetType === 'reply' ? 'Yorumu' : 'Konuyu');

export default function ForumAdminPage() {
  const [tab, setTab] = useState<Tab>('topics');
  const [phase, setPhase] = useState<Phase>('loading');
  const [message, setMessage] = useState('');
  const [reports, setReports] = useState<Report[]>([]);
  const [selected, setSelected] = useState<Report | null>(null);
  const [reason, setReason] = useState('');
  const [hidden, setHidden] = useState<Array<{ id: string; title?: string; topicId?: string; body?: string; status: string }>>([]);
  const [categories, setCategories] = useState<Array<{ id: string; name: string; active: boolean; sortOrder: number }>>([]);
  const [history, setHistory] = useState<Array<{ action: string; note: string; createdAt: string }>>([]);
  const [categoryName, setCategoryName] = useState('');
  const [canQuestions, setCanQuestions] = useState(false);
  const [canModerate, setCanModerate] = useState(false);
  const [canDelete, setCanDelete] = useState(false);
  const requestId = useRef(0);

  useEffect(() => {
    void adminRequest<{ permissions: string[] }>('/admin/access/session')
      .then((session) => {
        setCanQuestions(session.permissions.includes('forum.question.manage'));
        setCanModerate(session.permissions.includes('forum.moderate'));
        setCanDelete(session.permissions.includes('forum.delete'));
      })
      .catch(() => undefined);
  }, []);

  useEffect(() => {
    void load('topics');
  }, []);

  async function load(next: Tab) {
    const id = ++requestId.current;
    setTab(next);
    setPhase('loading');
    setSelected(null);
    try {
      if (next === 'topics' || next === 'questions') {
        if (id !== requestId.current) return;
        setPhase('ready');
        setMessage('');
        return;
      }
      if (next === 'reports') {
        const body = await adminRequest<{ items: Report[] }>('/forum/admin/reports');
        if (id !== requestId.current) return;
        setReports(body.items);
      }
      if (next === 'hidden') {
        const topics = await adminRequest<{ items: Array<{ id: string; title: string; status: string }> }>('/forum/admin/topics');
        const replies = await adminRequest<{ items: Array<{ id: string; topicId: string; body: string; status: string }> }>('/forum/admin/replies');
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

  async function remove(path: string, name: string, why?: string) {
    if (window.confirm(`${name} silmek istediğine emin misin? Bekleyen şikâyetleri kapanır. Bu işlem panelden geri alınamaz.`)) {
      await act(path, { reason: why }, 'DELETE');
    }
  }

  async function act(path: string, body?: unknown, method: 'POST' | 'DELETE' = 'POST') {
    try {
      await adminRequest(path, { method, body: JSON.stringify(body ?? {}) });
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
    <section>
      <h1>Forum</h1>
      <p className="lede">Konular ve yorumlar buradan yönetilir. Menü yetkiye göre gizlenir. Her işlem sunucuda yeniden kontrol edilir.</p>
      {phase === 'loading' && tab !== 'topics' ? <p>Yükleniyor.</p> : null}
      {phase === 'error' ? <p className="status status-error">{message}</p> : null}
      <div className="tabs" role="tablist" aria-label="Forum bölümleri">
        {forumTabs.filter((item) => item.id !== 'questions' || canQuestions).map((item) => (
          <button key={item.id} type="button" role="tab" aria-selected={tab === item.id} onClick={() => void load(item.id)}>{item.label}</button>
        ))}
      </div>
      {tab === 'topics' ? <ForumCatalog /> : null}
      {tab === 'questions' && canQuestions ? <ForumQuestions canManage /> : null}
      {phase === 'ready' && tab === 'reports' ? (
        <ul className="records">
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
          <div className="stack">
          <input value={reason} onChange={(event) => setReason(event.target.value)} placeholder="Gerekçe" aria-label="Gerekçe" />
          <div className="row-actions">
          <button type="button" onClick={() => void act(`/forum/admin/reports/${selected.id}/start`)}>İşleme al</button>
          <button type="button" onClick={() => void act(`/forum/admin/reports/${selected.id}/resolve`, { reason })}>Sonuçlandır</button>
          <button type="button" onClick={() => void act(`/forum/admin/reports/${selected.id}/reject`, { reason })}>Reddet</button>
          <button type="button" onClick={() => void act(`${targetPath(selected)}/hide`, { reason })}>{targetName(selected)} gizle</button>
          <button type="button" onClick={() => void act(`${targetPath(selected)}/restore`, { reason })}>{targetName(selected)} geri aç</button>
          {canDelete ? <button type="button" className="danger" onClick={() => void remove(targetPath(selected), targetName(selected), reason)}>{targetName(selected)} sil</button> : null}
          {selected.targetType === 'topic' ? (
            <>
              <button type="button" onClick={() => void act(`/forum/admin/topics/${selected.targetId}/pin`)}>Sabitle</button>
              <button type="button" onClick={() => void act(`/forum/admin/topics/${selected.targetId}/unpin`)}>Sabitlemeyi kaldır</button>
              <button type="button" onClick={() => void act(`/forum/admin/topics/${selected.targetId}/resolve`)}>Çözüldü işaretle</button>
              <button type="button" onClick={() => void act(`/forum/admin/topics/${selected.targetId}/reopen`)}>Çözüldü işaretini kaldır</button>
            </>
          ) : null}
          </div>
          </div>
        </article>
      ) : null}
      {phase === 'ready' && tab === 'hidden' ? (
        <ul className="records">
          {hidden.map((item) => {
            const target = { targetType: item.topicId ? 'reply' : 'topic', targetId: item.id };
            return (
              <li key={item.id}>
                <p>{item.topicId ? `Yorum: ${item.body}` : `Konu: ${item.title}`}</p>
                <div className="row-actions">
                  {canModerate ? <button type="button" onClick={() => void act(`${targetPath(target)}/restore`)}>Geri aç</button> : null}
                  {canDelete ? <button type="button" className="danger" onClick={() => void remove(targetPath(target), targetName(target))}>Sil</button> : null}
                </div>
              </li>
            );
          })}
        </ul>
      ) : null}
      {phase === 'ready' && tab === 'categories' ? (
        <form className="stack" onSubmit={(event) => { event.preventDefault(); void act('/forum/admin/categories', { name: categoryName }); }}>
          <ul className="records">{categories.map((item) => <li key={item.id}>{item.name} · {item.active ? 'açık' : 'kapalı'} · {item.sortOrder}</li>)}</ul>
          <input value={categoryName} onChange={(event) => setCategoryName(event.target.value)} placeholder="Kategori adı" />
          <button type="submit">Kategori ekle</button>
        </form>
      ) : null}
      {phase === 'ready' && tab === 'history' ? <ul className="records">{history.map((item) => <li key={`${item.createdAt}-${item.action}`}>{item.action} · {item.note}</li>)}</ul> : null}
      {empty ? <p>Kayıt yok.</p> : null}
    </section>
  );
}
