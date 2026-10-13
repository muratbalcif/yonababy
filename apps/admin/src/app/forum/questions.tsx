'use client';

import { FormEvent, useEffect, useState } from 'react';
import { adminRequest, describeAdminError } from '@/features/content/content-api';

type Category = { id: string; name: string };
type Question = {
  id: string;
  categoryId: string;
  categoryName: string;
  question: string;
  description: string | null;
  sortOrder: number;
  isActive: boolean;
  isFeatured: boolean;
};
type Draft = {
  id?: string;
  categoryId: string;
  question: string;
  description: string;
  sortOrder: number;
  isActive: boolean;
  isFeatured: boolean;
};

const empty: Draft = { categoryId: '', question: '', description: '', sortOrder: 0, isActive: true, isFeatured: false };

export function ForumQuestions({ canManage }: { canManage: boolean }) {
  const [categories, setCategories] = useState<Category[]>([]);
  const [rows, setRows] = useState<Question[]>([]);
  const [assigned, setAssigned] = useState<Record<string, string>>({});
  const [categoryId, setCategoryId] = useState('');
  const [query, setQuery] = useState('');
  const [draft, setDraft] = useState<Draft>(empty);
  const [month, setMonth] = useState(monthKey(istanbulToday()));
  const [error, setError] = useState('');

  async function load(nextMonth = month) {
    const [cats, list, plan] = await Promise.all([
      adminRequest<{ categories: Category[] }>('/forum/categories'),
      adminRequest<{ items: Question[] }>('/forum/admin/question-templates'),
      adminRequest<{ items: Array<{ day: string; templateId: string }> }>(`/forum/admin/question-templates/daily${monthRange(nextMonth)}`),
    ]);
    setCategories(cats.categories);
    setRows(list.items);
    setAssigned(Object.fromEntries(plan.items.map((item) => [item.day, item.templateId])));
    setDraft((current) => ({ ...current, categoryId: current.categoryId || cats.categories[0]?.id || '' }));
  }

  useEffect(() => {
    void load(month).catch((reason: unknown) => setError(describeAdminError(reason)));
  }, [month]);

  async function save(event: FormEvent) {
    event.preventDefault();
    setError('');
    const body = {
      categoryId: draft.categoryId,
      question: draft.question,
      description: draft.description,
      sortOrder: Number(draft.sortOrder),
      isActive: draft.isActive,
      isFeatured: draft.isFeatured,
    };
    try {
      if (draft.id) {
        await adminRequest(`/forum/admin/question-templates/${draft.id}`, { method: 'PATCH', body: JSON.stringify(body) });
      } else {
        await adminRequest('/forum/admin/question-templates', { method: 'POST', body: JSON.stringify(body) });
      }
      setDraft({ ...empty, categoryId: draft.categoryId });
      await load();
    } catch (reason) {
      setError(describeAdminError(reason));
    }
  }

  async function deactivate(id: string) {
    try {
      await adminRequest(`/forum/admin/question-templates/${id}`, { method: 'DELETE' });
      await load();
    } catch (reason) {
      setError(describeAdminError(reason));
    }
  }

  async function assign(date: string, templateId: string) {
    try {
      if (!templateId) {
        await adminRequest(`/forum/admin/question-templates/daily/${date}`, { method: 'DELETE' });
      } else {
        await adminRequest('/forum/admin/question-templates/daily', {
          method: 'PUT',
          body: JSON.stringify({ date, templateId }),
        });
      }
      await load();
    } catch (reason) {
      setError(describeAdminError(reason));
    }
  }

  const days = monthDays(month);
  const active = rows.filter((item) => item.isActive);
  const visible = rows.filter((item) => (
    (!categoryId || item.categoryId === categoryId)
    && (!query.trim() || item.question.toLocaleLowerCase('tr').includes(query.trim().toLocaleLowerCase('tr')))
  ));

  return (
    <section className="stack">
      <div className="row-actions">
        <select aria-label="Kategori filtresi" value={categoryId} onChange={(event) => setCategoryId(event.target.value)}>
          <option value="">Tüm kategoriler</option>
          {categories.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}
        </select>
        <input aria-label="Soru ara" value={query} placeholder="Soru ara" onChange={(event) => setQuery(event.target.value)} />
      </div>
      {error ? <p className="status status-error" role="alert">{error}</p> : null}
      {canManage ? (
        <form className="stack" onSubmit={save}>
          <select aria-label="Kategori" value={draft.categoryId} onChange={(event) => setDraft({ ...draft, categoryId: event.target.value })}>
            {categories.map((item) => <option key={item.id} value={item.id}>{item.name}</option>)}
          </select>
          <input aria-label="Soru" required maxLength={120} value={draft.question} onChange={(event) => setDraft({ ...draft, question: event.target.value })} />
          <textarea aria-label="Açıklama" maxLength={400} value={draft.description} onChange={(event) => setDraft({ ...draft, description: event.target.value })} />
          <input aria-label="Sıra" type="number" min={0} max={10000} value={draft.sortOrder} onChange={(event) => setDraft({ ...draft, sortOrder: Number(event.target.value) })} />
          <label><input type="checkbox" checked={draft.isActive} onChange={(event) => setDraft({ ...draft, isActive: event.target.checked })} /> Aktif</label>
          <label><input type="checkbox" checked={draft.isFeatured} onChange={(event) => setDraft({ ...draft, isFeatured: event.target.checked })} /> Öne çıkan</label>
          <button type="submit">{draft.id ? 'Soruyu güncelle' : 'Soru ekle'}</button>
        </form>
      ) : null}
      <ul className="records">
        {visible.map((item) => (
          <li key={item.id}>
            <strong>{item.question}</strong>
            <p>{item.categoryName} · sıra {item.sortOrder} · {item.isActive ? 'Aktif' : 'Pasif'}{item.isFeatured ? ' · Öne çıkan' : ''}</p>
            {canManage ? (
              <div className="row-actions">
                <button type="button" onClick={() => setDraft({ ...item, description: item.description ?? '' })}>Düzenle</button>
                {item.isActive ? <button type="button" onClick={() => void deactivate(item.id)}>Pasifleştir</button> : null}
              </div>
            ) : null}
          </li>
        ))}
      </ul>
      <div className="row-actions">
        <button type="button" onClick={() => setMonth(shiftMonth(month, -1))}>Önceki ay</button>
        <strong>{month}</strong>
        <button type="button" onClick={() => setMonth(shiftMonth(month, 1))}>Sonraki ay</button>
      </div>
      <ul className="records">
        {days.map((date) => (
          <li key={date}>
            <label className="row-actions">
              <span>{date}</span>
              <select
                aria-label={`${date} günün sorusu`}
                disabled={!canManage}
                value={assigned[date] ?? ''}
                onChange={(event) => void assign(date, event.target.value)}
              >
                <option value="">Otomatik</option>
                {active.map((item) => <option key={item.id} value={item.id}>{item.question}</option>)}
              </select>
            </label>
          </li>
        ))}
      </ul>
    </section>
  );
}

function monthRange(month: string): string {
  const [year, value] = month.split('-').map(Number);
  const last = new Date(Date.UTC(year, value, 0)).getUTCDate();
  return `?from=${month}-01&to=${month}-${String(last).padStart(2, '0')}`;
}

function monthDays(month: string): string[] {
  const [year, value] = month.split('-').map(Number);
  const last = new Date(Date.UTC(year, value, 0)).getUTCDate();
  return Array.from({ length: last }, (_, index) => `${month}-${String(index + 1).padStart(2, '0')}`);
}

function istanbulToday(): string {
  return new Intl.DateTimeFormat('en-CA', { timeZone: 'Europe/Istanbul', year: 'numeric', month: '2-digit', day: '2-digit' }).format(new Date());
}

function monthKey(date: string): string {
  return date.slice(0, 7);
}

function shiftMonth(month: string, delta: number): string {
  const [year, value] = month.split('-').map(Number);
  const next = new Date(Date.UTC(year, value - 1 + delta, 1));
  return `${next.getUTCFullYear()}-${String(next.getUTCMonth() + 1).padStart(2, '0')}`;
}
