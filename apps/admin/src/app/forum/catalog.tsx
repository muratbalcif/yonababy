'use client';

import { useEffect, useRef, useState } from 'react';
import { adminRequest, describeAdminError } from '@/features/content/content-api';

type Topic = {
  id: string;
  title: string;
  body: string;
  status: string;
  pinned: boolean;
  resolved: boolean;
  category: { id: string; name: string };
  author: { nickname: string; editorial?: boolean };
  replyCount: number;
  likeCount: number;
  reportCount: number;
  lastReplyAt: string | null;
  createdAt: string;
};

type Reply = {
  id: string;
  body: string;
  status: string;
  author: { nickname: string; editorial?: boolean };
  likeCount: number;
  reportCount: number;
  createdAt: string;
};

type Report = { id: string; reason: string; note: string | null; status: string; createdAt: string };
type Board = { topics: number; replies: number; todayTopics: number; openReports: number };
type Confirm =
  | { kind: 'reply'; id: string }
  | { kind: 'topic'; id: string };
type Toast = { kind: 'success' | 'error'; text: string };

const chips = [
  { id: 'all', label: 'Tümü' },
  { id: 'visible', label: 'Aktif' },
  { id: 'hidden', label: 'Gizli' },
  { id: 'reported', label: 'Şikayetli' },
] as const;

function when(iso: string) {
  return new Intl.DateTimeFormat('tr-TR', {
    timeZone: 'Europe/Istanbul',
    day: '2-digit',
    month: '2-digit',
    year: 'numeric',
    hour: '2-digit',
    minute: '2-digit',
  }).format(new Date(iso));
}

function statusLabel(status: string) {
  if (status === 'visible') return 'Aktif';
  if (status === 'hidden') return 'Gizli';
  return status;
}

export function ForumCatalog() {
  const [board, setBoard] = useState<Board | null>(null);
  const [items, setItems] = useState<Topic[]>([]);
  const [categories, setCategories] = useState<Array<{ id: string; name: string }>>([]);
  const [canModerate, setCanModerate] = useState(false);
  const [draftQ, setDraftQ] = useState('');
  const [q, setQ] = useState('');
  const [categoryId, setCategoryId] = useState('');
  const [status, setStatus] = useState('');
  const [created, setCreated] = useState('');
  const [reported, setReported] = useState(false);
  const [page, setPage] = useState(1);
  const [hasMore, setHasMore] = useState(false);
  const [phase, setPhase] = useState<'loading' | 'ready' | 'error'>('loading');
  const [message, setMessage] = useState('');
  const [topic, setTopic] = useState<Topic | null>(null);
  const [replies, setReplies] = useState<Reply[]>([]);
  const [replyPage, setReplyPage] = useState(1);
  const [replyMore, setReplyMore] = useState(false);
  const [includeHidden, setIncludeHidden] = useState(false);
  const [replyDetail, setReplyDetail] = useState<Reply | null>(null);
  const [reports, setReports] = useState<Report[] | null>(null);
  const [confirm, setConfirm] = useState<Confirm | null>(null);
  const [toast, setToast] = useState<Toast | null>(null);
  const [busy, setBusy] = useState(false);
  const requestId = useRef(0);

  useEffect(() => {
    void adminRequest<{ permissions: string[] }>('/admin/access/session')
      .then((session) => setCanModerate(session.permissions.includes('forum.moderate')))
      .catch(() => setCanModerate(false));
    void adminRequest<{ categories: Array<{ id: string; name: string }> }>('/forum/admin/categories')
      .then((body) => setCategories(body.categories))
      .catch(() => setCategories([]));
  }, []);

  useEffect(() => {
    const id = ++requestId.current;
    const params = new URLSearchParams({ page: String(page), limit: '20' });
    if (q.trim()) params.set('q', q.trim());
    if (categoryId) params.set('categoryId', categoryId);
    if (status) params.set('status', status);
    if (created) params.set('created', created);
    if (reported) params.set('reported', 'true');
    void Promise.all([
      adminRequest<{ items: Topic[]; hasMore: boolean }>(`/forum/admin/catalog?${params.toString()}`),
      adminRequest<Board>('/forum/admin/board'),
    ]).then(([list, stats]) => {
      if (id !== requestId.current) return;
      setItems(list.items);
      setHasMore(list.hasMore);
      setBoard(stats);
      setPhase('ready');
      setMessage('');
    }).catch((error: unknown) => {
      if (id !== requestId.current) return;
      setPhase('error');
      setMessage(describeAdminError(error));
      setItems([]);
    });
  }, [page, q, categoryId, status, created, reported]);

  async function openTopic(item: Topic, hidden = includeHidden) {
    setTopic(item);
    setReplyDetail(null);
    setReports(null);
    setReplyPage(1);
    try {
      const detail = await adminRequest<{ topic: Topic; replies: Reply[]; hasMore: boolean }>(
        `/forum/admin/catalog/${item.id}?limit=20${hidden ? '&includeHidden=true' : ''}`,
      );
      setTopic(detail.topic);
      setReplies(detail.replies);
      setReplyMore(detail.hasMore);
    } catch (error) {
      setToast({ kind: 'error', text: describeAdminError(error) });
    }
  }

  async function moreReplies() {
    if (!topic) return;
    const next = replyPage + 1;
    const detail = await adminRequest<{ replies: Reply[]; hasMore: boolean }>(
      `/forum/admin/catalog/${topic.id}?page=${next}&limit=20${includeHidden ? '&includeHidden=true' : ''}`,
    );
    setReplies((current) => [...current, ...detail.replies]);
    setReplyPage(next);
    setReplyMore(detail.hasMore);
  }

  async function showReports(targetType: 'topic' | 'reply', targetId: string) {
    if (!topic) return;
    try {
      const body = await adminRequest<{ items: Report[] }>(
        `/forum/admin/catalog/${topic.id}/reports?targetType=${targetType}&targetId=${targetId}`,
      );
      setReports(body.items);
    } catch (error) {
      setToast({ kind: 'error', text: describeAdminError(error) });
    }
  }

  async function mutate(path: string, success: string) {
    setBusy(true);
    try {
      await adminRequest(path, { method: 'POST', body: '{}' });
      setToast({ kind: 'success', text: success });
      return true;
    } catch (error) {
      setToast({ kind: 'error', text: describeAdminError(error) });
      return false;
    } finally {
      setBusy(false);
    }
  }

  async function removeReply() {
    if (confirm?.kind !== 'reply' || !topic) return;
    const id = confirm.id;
    setBusy(true);
    try {
      await adminRequest(`/forum/admin/replies/${id}/hide`, { method: 'POST', body: '{}' });
      setReplies((current) => (
        includeHidden
          ? current.map((item) => (item.id === id ? { ...item, status: 'hidden' } : item))
          : current.filter((item) => item.id !== id)
      ));
      const count = Math.max(0, topic.replyCount - (replies.find((item) => item.id === id)?.status === 'visible' ? 1 : 0));
      setTopic({ ...topic, replyCount: count });
      setItems((current) => current.map((item) => (item.id === topic.id ? { ...item, replyCount: count } : item)));
      const wasVisible = replies.find((item) => item.id === id)?.status === 'visible';
      setBoard((current) => (current && wasVisible ? { ...current, replies: Math.max(0, current.replies - 1) } : current));
      setConfirm(null);
      setReplyDetail(null);
      setToast({ kind: 'success', text: 'Yorum silindi.' });
    } catch {
      setToast({ kind: 'error', text: 'Yorum silinemedi.' });
    } finally {
      setBusy(false);
    }
  }

  async function pinTopic(item: Topic) {
    const next = item.pinned ? 'unpin' : 'pin';
    const ok = await mutate(`/forum/admin/topics/${item.id}/${next}`, item.pinned ? 'Sabitleme kalktı.' : 'Konu sabitlendi.');
    if (!ok) return;
    setItems((current) => current.map((row) => (row.id === item.id ? { ...row, pinned: !item.pinned } : row)));
    setTopic((current) => (current?.id === item.id ? { ...current, pinned: !item.pinned } : current));
  }

  async function hideTopic(id: string) {
    const ok = await mutate(`/forum/admin/topics/${id}/hide`, 'Konu gizlendi.');
    if (!ok) return;
    setConfirm(null);
    setItems((current) => current.map((item) => (item.id === id ? { ...item, status: 'hidden' } : item)));
    setTopic((current) => (current?.id === id ? { ...current, status: 'hidden' } : current));
    if (status === 'visible') {
      setItems((current) => current.filter((item) => item.id !== id));
    }
  }

  async function restoreTopic(id: string) {
    const ok = await mutate(`/forum/admin/topics/${id}/restore`, 'Konu açıldı.');
    if (!ok) return;
    setItems((current) => current.map((item) => (item.id === id ? { ...item, status: 'visible' } : item)));
    setTopic((current) => (current?.id === id ? { ...current, status: 'visible' } : current));
  }

  function applyChip(id: (typeof chips)[number]['id']) {
    const nextReported = id === 'reported';
    const nextStatus = id === 'visible' || id === 'hidden' ? id : '';
    if (nextReported === reported && nextStatus === status && page === 1) return;
    setPhase('loading');
    setPage(1);
    setReported(nextReported);
    setStatus(nextStatus);
  }

  const chip = reported ? 'reported' : status || 'all';

  return (
    <div className="stack forum-catalog">
      {board ? (
        <div className="stat-grid result-card">
          <p><span>Toplam konu</span><strong>{board.topics}</strong></p>
          <p><span>Toplam yorum</span><strong>{board.replies}</strong></p>
          <p><span>Bugün açılan</span><strong>{board.todayTopics}</strong></p>
          <p><span>Bekleyen şikayet</span><strong>{board.openReports}</strong></p>
        </div>
      ) : null}
      <form className="filter-bar" onSubmit={(event) => {
        event.preventDefault();
        if (draftQ === q && page === 1) return;
        setPhase('loading');
        setPage(1);
        setQ(draftQ);
      }}>
        <label>Konu ara
          <input value={draftQ} onChange={(event) => setDraftQ(event.target.value)} placeholder="Konu ara..." />
        </label>
        <label>Kategori
          <select value={categoryId} onChange={(event) => { setPhase('loading'); setCategoryId(event.target.value); setPage(1); }}>
            <option value="">Tümü</option>
            {categories.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}
          </select>
        </label>
        <label>Durum
          <select value={status} onChange={(event) => { setPhase('loading'); setStatus(event.target.value); setReported(false); setPage(1); }}>
            <option value="">Tümü</option>
            <option value="visible">Aktif</option>
            <option value="hidden">Gizli</option>
          </select>
        </label>
        <label>Tarih
          <select value={created} onChange={(event) => { setPhase('loading'); setCreated(event.target.value); setPage(1); }}>
            <option value="">Tümü</option>
            <option value="today">Bugün</option>
            <option value="week">Son 7 gün</option>
            <option value="month">Son 30 gün</option>
          </select>
        </label>
        <button type="submit">Ara</button>
      </form>
      <div className="segment" role="group" aria-label="Hızlı süzgeç">
        {chips.map((item) => (
          <button key={item.id} type="button" aria-pressed={chip === item.id} onClick={() => applyChip(item.id)}>{item.label}</button>
        ))}
      </div>
      {phase === 'loading' ? <p>Yükleniyor.</p> : null}
      {phase === 'error' ? <p className="status status-error">{message}</p> : null}
      {phase === 'ready' && items.length === 0 ? <p>Konu yok.</p> : null}
      <div className="data-table-wrap">
        <table className="data">
          <thead>
            <tr>
              <th>Konu</th>
              <th>Kategori</th>
              <th>Kullanıcı</th>
              <th>Yorum</th>
              <th>Beğeni</th>
              <th>Durum</th>
              <th aria-label="İşlem" />
            </tr>
          </thead>
          <tbody>
            {items.map((item) => (
              <tr key={item.id} className="is-clickable" onClick={() => void openTopic(item)}>
                <td>{item.title}{item.author.editorial ? <span className="badge"> Editöryal</span> : null}{item.reportCount > 0 ? <span className="badge badge-wait"> {item.reportCount} şikayet</span> : null}</td>
                <td>{item.category.name}</td>
                <td>@{item.author.nickname}</td>
                <td>{item.replyCount}</td>
                <td>{item.likeCount}</td>
                <td><span className={item.status === 'visible' ? 'badge badge-ok' : 'badge'}>{statusLabel(item.status)}</span></td>
                <td onClick={(event) => event.stopPropagation()}>
                  <TopicMenu
                    item={item}
                    canModerate={canModerate}
                    onOpen={() => void openTopic(item)}
                    onHide={() => setConfirm({ kind: 'topic', id: item.id })}
                    onRestore={() => void restoreTopic(item.id)}
                    onPin={() => void pinTopic(item)}
                    onReports={() => { void openTopic(item); void showReports('topic', item.id); }}
                  />
                </td>
              </tr>
            ))}
          </tbody>
        </table>
      </div>
      <ul className="data-cards">
        {items.map((item) => (
          <li key={item.id}>
            <button type="button" className="forum-card" onClick={() => void openTopic(item)}>
              <strong>{item.title}</strong>
              <span>@{item.author.nickname}</span>
              <span>{item.replyCount} yorum · {item.likeCount} beğeni</span>
              <span>{when(item.createdAt)}</span>
            </button>
            <TopicMenu
              item={item}
              canModerate={canModerate}
              onOpen={() => void openTopic(item)}
              onHide={() => setConfirm({ kind: 'topic', id: item.id })}
              onRestore={() => void restoreTopic(item.id)}
              onPin={() => void pinTopic(item)}
              onReports={() => { void openTopic(item); void showReports('topic', item.id); }}
            />
          </li>
        ))}
      </ul>
      <div className="row-actions">
        <button type="button" disabled={page <= 1} onClick={() => { setPhase('loading'); setPage((current) => current - 1); }}>Önceki</button>
        <button type="button" disabled={!hasMore} onClick={() => { setPhase('loading'); setPage((current) => current + 1); }}>Sonraki</button>
      </div>
      {topic ? (
        <div className="drawer-root">
          <button type="button" className="drawer-scrim" aria-label="Kapat" onClick={() => setTopic(null)} />
          <aside className="drawer forum-drawer" role="dialog" aria-label="Forum konusu">
            <div className="drawer-head">
              <h2>Forum konusu</h2>
              <button type="button" onClick={() => setTopic(null)} aria-label="Kapat">×</button>
            </div>
            <p className="badge">{topic.category.name}</p>
            <h3>{topic.title}</h3>
            <p>Kullanıcı: @{topic.author.nickname}{topic.author.editorial ? ' · Editöryal' : ''}</p>
            {canModerate && topic.author.editorial ? (
              <EditorialTopicForm
                key={topic.id}
                topic={topic}
                busy={busy}
                onSave={async (title, body) => {
                  await adminRequest(`/forum/admin/topics/${topic.id}`, { method: 'PATCH', body: JSON.stringify({ title, body }) });
                  setTopic({ ...topic, title, body });
                  setItems((current) => current.map((item) => (item.id === topic.id ? { ...item, title, body } : item)));
                  setToast({ kind: 'success', text: 'Editoryal konu güncellendi.' });
                }}
              />
            ) : null}
            <p>Tarih: {when(topic.createdAt)}</p>
            <h3>Konu</h3>
            <p>{topic.body}</p>
            <div className="row-actions">
              <span>Yorumlar ({topic.replyCount})</span>
              <label className="choice"><input type="checkbox" checked={includeHidden} onChange={(event) => { setIncludeHidden(event.target.checked); void openTopic(topic, event.target.checked); }} /> Gizlenen yorumlar</label>
            </div>
            <ul className="forum-replies">
              {replies.map((reply) => (
                <li key={reply.id}>
                  <div className="forum-reply-head">
                    <strong>@{reply.author.nickname}</strong>
                    <ActionMenu label={`${reply.author.nickname} işlemleri`} items={[
                      { label: 'Detayı Gör', onSelect: () => setReplyDetail(reply) },
                      ...(canModerate && reply.status === 'visible' ? [{ label: 'Sil', danger: true, onSelect: () => setConfirm({ kind: 'reply', id: reply.id }) }] : []),
                      ...(reply.reportCount > 0 ? [{ label: 'Şikayetleri Gör', onSelect: () => void showReports('reply', reply.id) }] : []),
                    ]} />
                  </div>
                  <p>{reply.body}</p>
                  <p className="forum-reply-meta">{when(reply.createdAt)} · ♥ {reply.likeCount} · Şikayet: {reply.reportCount}{reply.status === 'hidden' ? ' · Gizli' : ''}</p>
                </li>
              ))}
            </ul>
            {replyMore ? <button type="button" onClick={() => void moreReplies()}>Daha fazla yorum</button> : null}
            {reports ? (
              <section>
                <h3>Şikayetler</h3>
                {reports.length === 0 ? <p>Şikayet yok.</p> : null}
                <ul className="records">{reports.map((item) => <li key={item.id}>{item.reason} · {item.status}{item.note ? ` · ${item.note}` : ''}</li>)}</ul>
              </section>
            ) : null}
          </aside>
        </div>
      ) : null}
      {replyDetail ? (
        <div className="modal-root">
          <button type="button" className="modal-scrim" aria-label="Kapat" onClick={() => setReplyDetail(null)} />
          <div className="modal" role="dialog" aria-label="Yorum">
            <h2>@{replyDetail.author.nickname}{replyDetail.author.editorial ? ' · Editöryal' : ''}</h2>
            {canModerate && replyDetail.author.editorial ? (
              <EditorialReplyForm
                key={replyDetail.id}
                body={replyDetail.body}
                busy={busy}
                onSave={async (body) => {
                  await adminRequest(`/forum/admin/replies/${replyDetail.id}`, { method: 'PATCH', body: JSON.stringify({ body }) });
                  setReplies((current) => current.map((item) => (item.id === replyDetail.id ? { ...item, body } : item)));
                  setReplyDetail({ ...replyDetail, body });
                  setToast({ kind: 'success', text: 'Editoryal cevap güncellendi.' });
                }}
              />
            ) : <p>{replyDetail.body}</p>}
            <p>{when(replyDetail.createdAt)}</p>
            <button type="button" onClick={() => setReplyDetail(null)}>Kapat</button>
          </div>
        </div>
      ) : null}
      {confirm ? (
        <div className="modal-root">
          <div className="modal" role="dialog" aria-label="Silme onayı">
            <h2>{confirm.kind === 'reply' ? 'Bu yorumu silmek istediğinize emin misiniz?' : 'Bu konuyu gizlemek istediğinize emin misiniz?'}</h2>
            <p>{confirm.kind === 'reply' ? 'Yorum herkese kapanır. Gizlenenler sekmesinden geri açılabilir.' : 'Konu herkese kapanır. Gizlenenler sekmesinden geri açılabilir.'}</p>
            <div className="row-actions">
              <button type="button" onClick={() => setConfirm(null)}>Vazgeç</button>
              <button type="button" className="primary" disabled={busy} onClick={() => void (confirm.kind === 'reply' ? removeReply() : hideTopic(confirm.id))}>
                {confirm.kind === 'reply' ? 'Yorumu Sil' : 'Konuyu Gizle'}
              </button>
            </div>
          </div>
        </div>
      ) : null}
      {toast ? <div className="toasts"><p className={toast.kind === 'success' ? 'toast toast-success' : 'toast toast-error'}>{toast.text}</p></div> : null}
    </div>
  );
}

function EditorialTopicForm({
  topic,
  busy,
  onSave,
}: {
  topic: Topic;
  busy: boolean;
  onSave: (title: string, body: string) => Promise<void>;
}) {
  const [title, setTitle] = useState(topic.title);
  const [body, setBody] = useState(topic.body);
  const [error, setError] = useState('');
  return (
    <form onSubmit={(event) => {
      event.preventDefault();
      setError('');
      void onSave(title.trim(), body.trim()).catch((reason) => setError(describeAdminError(reason)));
    }}>
      <label>Başlık
        <input value={title} onChange={(event) => setTitle(event.target.value)} />
      </label>
      <label>Metin
        <textarea value={body} onChange={(event) => setBody(event.target.value)} rows={5} />
      </label>
      {error ? <p className="status status-error">{error}</p> : null}
      <button type="submit" disabled={busy}>Metni kaydet</button>
    </form>
  );
}

function EditorialReplyForm({ body: initial, busy, onSave }: { body: string; busy: boolean; onSave: (body: string) => Promise<void> }) {
  const [body, setBody] = useState(initial);
  const [error, setError] = useState('');
  return (
    <form onSubmit={(event) => {
      event.preventDefault();
      setError('');
      void onSave(body.trim()).catch((reason) => setError(describeAdminError(reason)));
    }}>
      <label>Cevap
        <textarea value={body} onChange={(event) => setBody(event.target.value)} rows={4} />
      </label>
      {error ? <p className="status status-error">{error}</p> : null}
      <button type="submit" disabled={busy}>Cevabı kaydet</button>
    </form>
  );
}

function TopicMenu({
  item,
  canModerate,
  onOpen,
  onHide,
  onRestore,
  onPin,
  onReports,
}: {
  item: Topic;
  canModerate: boolean;
  onOpen: () => void;
  onHide: () => void;
  onRestore: () => void;
  onPin: () => void;
  onReports: () => void;
}) {
  const items = [
    { label: 'Detayı Gör', onSelect: onOpen },
    { label: 'Yorumları Gör', onSelect: onOpen },
    ...(canModerate ? [
      { label: item.pinned ? 'Sabitlemeyi kaldır' : 'Sabitle', onSelect: onPin },
      item.status === 'hidden'
        ? { label: 'Geri aç', onSelect: onRestore }
        : { label: 'Sil', danger: true, onSelect: onHide },
    ] : []),
    ...(item.reportCount > 0 ? [{ label: 'Şikayetleri Gör', onSelect: onReports }] : []),
  ];
  return <ActionMenu label={`${item.title} işlemleri`} items={items} />;
}

function ActionMenu({ label, items }: { label: string; items: Array<{ label: string; onSelect: () => void; danger?: boolean }> }) {
  const [open, setOpen] = useState(false);
  return (
    <div className="forum-menu">
      <button type="button" aria-label={label} aria-expanded={open} aria-haspopup="menu" onClick={() => setOpen((value) => !value)}>⋮</button>
      {open ? (
        <ul role="menu">
          {items.map((item) => (
            <li key={item.label}>
              <button type="button" role="menuitem" className={item.danger ? 'danger' : undefined} onClick={() => { setOpen(false); item.onSelect(); }}>{item.label}</button>
            </li>
          ))}
        </ul>
      ) : null}
    </div>
  );
}
