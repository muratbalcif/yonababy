'use client';

import { FormEvent, useEffect, useRef, useState } from 'react';
import { adminRequest, describeAdminError, fetchAccess } from '@/features/content/content-api';
import { HadithConfirm } from './confirm';
import { doneText, fetchHadith, fetchHadithList, fetchSyncCard, performHadithAction } from './client';
import { HadithDetailDrawer } from './drawer';
import { HadithFilters, HadithQuickFilters } from './filters';
import { emptyFilters, isSyncRunning, type HadithActionId, type HadithDetail, type HadithFilters as Filters, type HadithRow, type SyncCard, type TranslationSummary } from './model';
import { HadithSourceCard } from './source-card';
import { PublishAllButton } from './publish-all';
import { HadithPager, HadithTable } from './table';
import { TranslationPanel } from './translation-panel';
import './hadith.css';

type Draft = Filters & { q: string };
type Pending = { id: string; action: 'approve' | 'reject' | 'publish' | 'retranslate' };
type MenuState = { id: string; top: number; left: number };
type Tab = 'ar' | 'en' | 'tr';

export default function HadithPage() {
  const [rows, setRows] = useState<HadithRow[]>([]);
  const [total, setTotal] = useState(0);
  const [page, setPage] = useState(1);
  const [pageSize, setPageSize] = useState(20);
  const [query, setQuery] = useState('');
  const [filters, setFilters] = useState<Filters>(emptyFilters());
  const [draft, setDraft] = useState<Draft>({ q: '', ...emptyFilters() });
  const [card, setCard] = useState<SyncCard | null>(null);
  const [summary, setSummary] = useState<TranslationSummary | null>(null);
  const [detail, setDetail] = useState<HadithDetail | null>(null);
  const [tab, setTab] = useState<Tab>('en');
  const [themes, setThemes] = useState<Array<{ id: string; label: string }>>([]);
  const [access, setAccess] = useState({ edit: false, approve: false, publish: false });
  const [watching, setWatching] = useState(false);
  const [showErrors, setShowErrors] = useState(false);
  const [menu, setMenu] = useState<MenuState | null>(null);
  const [pending, setPending] = useState<Pending | null>(null);
  const [busy, setBusy] = useState(false);
  const [tick, setTick] = useState(0);
  const [toast, setToast] = useState<{ tone: 'success' | 'error'; text: string } | null>(null);
  const queryRef = useRef({ page, pageSize, query, filters });
  useEffect(() => {
    queryRef.current = { page, pageSize, query, filters };
  });

  useEffect(() => {
    let cancelled = false;
    void fetchAccess().then((session) => {
      if (cancelled) {
        return;
      }
      setAccess({
        edit: session.permissions.includes('content.edit'),
        approve: session.permissions.includes('content.approve'),
        publish: session.permissions.includes('content.publish'),
      });
    }).catch(() => undefined);
    void adminRequest<{ items: Array<{ id: string; label: string }> }>('/admin/content/spirit/themes').then((payload) => {
      if (!cancelled) {
        setThemes(payload.items);
      }
    }).catch(() => undefined);
    return () => {
      cancelled = true;
    };
  }, []);

  useEffect(() => {
    let cancelled = false;
    void Promise.all([fetchHadithList(page, pageSize, query, filters), fetchSyncCard()]).then(([list, status]) => {
      if (cancelled) {
        return;
      }
      setRows(list.items);
      setTotal(list.total);
      setCard(status);
      setWatching(isSyncRunning(status));
    }).catch((error: unknown) => {
      if (!cancelled) {
        setToast({ tone: 'error', text: describeAdminError(error) });
      }
    });
    return () => {
      cancelled = true;
    };
  }, [page, pageSize, query, filters]);

  useEffect(() => {
    if (!watching) {
      return;
    }
    const timer = window.setInterval(() => {
      const current = queryRef.current;
      void fetchSyncCard().then(async (status) => {
        setCard(status);
        if (isSyncRunning(status)) {
          return;
        }
        setWatching(false);
        if (status.status === 'COMPLETED') {
          const list = await fetchHadithList(current.page, current.pageSize, current.query, current.filters);
          setRows(list.items);
          setTotal(list.total);
          setToast({ tone: 'success', text: 'Senkronizasyon tamamlandı.' });
          return;
        }
        setToast({ tone: 'error', text: status.lastError || 'Eşitleme tamamlanamadı.' });
      }).catch((error: unknown) => {
        setToast({ tone: 'error', text: describeAdminError(error) });
      });
    }, 3000);
    return () => window.clearInterval(timer);
  }, [watching]);

  useEffect(() => {
    if (!toast) {
      return;
    }
    const timer = window.setTimeout(() => setToast(null), 4200);
    return () => window.clearTimeout(timer);
  }, [toast]);

  useEffect(() => {
    function onKey(event: KeyboardEvent) {
      if (event.key !== 'Escape') {
        return;
      }
      if (pending) {
        setPending(null);
        return;
      }
      if (menu) {
        setMenu(null);
        return;
      }
      if (detail) {
        setDetail(null);
      }
    }
    document.addEventListener('keydown', onKey);
    return () => document.removeEventListener('keydown', onKey);
  }, [pending, menu, detail]);

  async function reload() {
    const list = await fetchHadithList(page, pageSize, query, filters);
    setRows(list.items);
    setTotal(list.total);
  }

  async function open(id: string, next: Tab) {
    setMenu(null);
    setTab(next);
    try {
      setDetail(await fetchHadith(id));
    } catch (error) {
      setToast({ tone: 'error', text: describeAdminError(error) });
    }
  }

  function ask(id: string, action: HadithActionId) {
    setMenu(null);
    if (action === 'detail') {
      void open(id, 'en');
      return;
    }
    if (action === 'translation') {
      void open(id, 'tr');
      return;
    }
    if (action === 'approve' || action === 'reject' || action === 'publish' || action === 'retranslate') {
      setPending({ id, action });
      return;
    }
    void run(id, action);
  }

  async function run(id: string, action: HadithActionId) {
    setBusy(true);
    try {
      await performHadithAction(id, action);
      if (detail?.id === id) {
        setDetail(await fetchHadith(id));
      }
      await reload();
      setTick((value) => value + 1);
      setPending(null);
      setToast({ tone: 'success', text: doneText(action) });
    } catch (error) {
      setToast({ tone: 'error', text: describeAdminError(error) });
    } finally {
      setBusy(false);
    }
  }

  async function syncAll() {
    setShowErrors(false);
    try {
      await adminRequest('/admin/quran/hadith/sync', { method: 'POST' });
      setWatching(true);
      setToast({ tone: 'success', text: 'Senkronizasyon çalışıyor' });
    } catch (error) {
      setToast({ tone: 'error', text: describeAdminError(error) });
    }
  }

  async function save(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    if (!detail) {
      return;
    }
    const form = new FormData(event.currentTarget);
    const week = String(form.get('week') ?? '');
    setBusy(true);
    try {
      await adminRequest(`/admin/quran/hadith/${detail.id}`, {
        method: 'PATCH',
        body: JSON.stringify({
          themeId: String(form.get('themeId') ?? '') || null,
          weekStart: week === '' ? null : Number(week),
          weekEnd: week === '' ? null : Number(week),
          priority: Number(form.get('priority') ?? detail.priority),
          turkishText: String(form.get('turkishText') ?? ''),
          turkishTranslator: String(form.get('turkishTranslator') ?? '') || null,
          translationSource: String(form.get('translationSource') ?? '') || null,
          translationNote: String(form.get('translationNote') ?? '') || null,
        }),
      });
      setDetail(await fetchHadith(detail.id));
      await reload();
      setToast({ tone: 'success', text: 'Tema ve hafta kaydedildi.' });
    } catch (error) {
      setToast({ tone: 'error', text: describeAdminError(error) });
    } finally {
      setBusy(false);
    }
  }

  function applyFilters(event: FormEvent<HTMLFormElement>) {
    event.preventDefault();
    setPage(1);
    setQuery(draft.q);
    setFilters({
      collection: draft.collection,
      themeId: draft.themeId,
      grade: draft.grade,
      verified: draft.verified,
      published: draft.published,
      translationStatus: draft.translationStatus,
    });
  }

  return (
    <section className="page hadith-page">
      <header>
        <h1>Hadisler</h1>
        <p className="lede">Hadisler Quran Foundation Hadiths by Ayah kaydından taslak olarak gelir. Yeni kayıt kendiliğinden yayımlanmaz.</p>
      </header>
      <HadithSourceCard card={card} running={watching} canEdit={access.edit} showErrors={showErrors} onSync={() => void syncAll()} onToggleErrors={() => setShowErrors((open) => !open)} />
      <TranslationPanel canEdit={access.edit} canApprove={access.approve} refreshKey={tick} onSummary={setSummary} onSettled={() => void reload().catch(() => undefined)} />
      <section className="hadith-card">
        <div className="hadith-card-head">
          <h2>Hadis Listesi</h2>
          {access.publish ? (
            <PublishAllButton onPublished={(published) => {
              setToast({ tone: 'success', text: `${published} hadis yayına alındı.` });
              void reload().then(() => {
                if (detail) {
                  return open(detail.id, tab);
                }
                return undefined;
              }).catch((error: unknown) => setToast({ tone: 'error', text: describeAdminError(error) }));
            }} />
          ) : null}
        </div>
        <HadithFilters draft={draft} themes={themes} onSubmit={applyFilters} onDraft={(name, value) => setDraft((current) => ({ ...current, [name]: value }))} />
        <HadithQuickFilters
          active={filters.translationStatus}
          summary={summary}
          onSelect={(status) => {
            setPage(1);
            setDraft((current) => ({ ...current, translationStatus: status }));
            setFilters((current) => ({ ...current, translationStatus: status }));
          }}
        />
        <HadithTable
          rows={rows}
          access={access}
          menuId={menu?.id ?? null}
          menuStyle={menu}
          onOpen={(id) => void open(id, 'en')}
          onMenu={(row, rect) => {
            const height = 320;
            const top = rect.bottom + height > window.innerHeight ? Math.max(8, rect.top - height) : rect.bottom + 6;
            const left = Math.max(8, Math.min(rect.right - 210, window.innerWidth - 220));
            setMenu((current) => current?.id === row.id ? null : { id: row.id, top, left });
          }}
          onAction={(id, action) => ask(id, action)}
          onMenuClose={() => setMenu(null)}
        />
        <HadithPager page={page} pageSize={pageSize} total={total} onPage={setPage} onPageSize={(size) => { setPage(1); setPageSize(size); }} />
      </section>
      {detail ? (
        <HadithDetailDrawer detail={detail} tab={tab} access={access} busy={busy} themes={themes} onTab={setTab} onClose={() => setDetail(null)} onAction={ask} onSave={(event) => void save(event)} />
      ) : null}
      {pending ? (
        <HadithConfirm action={pending.action} busy={busy} onCancel={() => setPending(null)} onConfirm={() => void run(pending.id, pending.action)} />
      ) : null}
      {toast ? <div className="toasts"><p className={toast.tone === 'success' ? 'toast toast-success' : 'toast toast-error'}>{toast.text}</p></div> : null}
    </section>
  );
}
