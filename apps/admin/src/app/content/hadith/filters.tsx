import { FormEvent } from 'react';
import { formatCount, type HadithFilters, type TranslationSummary } from './model';

const chips: Array<{ id: string; label: string; key: keyof TranslationSummary | 'total' }> = [
  { id: '', label: 'Tümü', key: 'total' },
  { id: 'REVIEW_REQUIRED', label: 'İnceleme', key: 'review' },
  { id: 'APPROVED', label: 'Onaylı', key: 'approved' },
  { id: 'FAILED', label: 'Hatalı', key: 'failed' },
  { id: 'NONE', label: 'Eksik', key: 'missing' },
];

export function HadithFilters({
  draft,
  themes,
  onSubmit,
  onDraft,
}: {
  draft: HadithFilters & { q: string };
  themes: Array<{ id: string; label: string }>;
  onSubmit: (event: FormEvent<HTMLFormElement>) => void;
  onDraft: (name: string, value: string) => void;
}) {
  return (
    <form className="hadith-filters" onSubmit={onSubmit}>
      <input name="q" value={draft.q} onChange={(event) => onDraft('q', event.target.value)} placeholder="Hadis / metin ara..." aria-label="Hadis veya metin ara" />
      <input name="collection" value={draft.collection} onChange={(event) => onDraft('collection', event.target.value)} placeholder="Koleksiyon" aria-label="Koleksiyon" />
      <select name="translationStatus" value={draft.translationStatus} onChange={(event) => onDraft('translationStatus', event.target.value)} aria-label="Çeviri durumu">
        <option value="">Çeviri durumu</option>
        <option value="NONE">Çeviri yok</option>
        <option value="QUEUED">Kuyrukta</option>
        <option value="TRANSLATING">Çevriliyor</option>
        <option value="REVIEW_REQUIRED">İnceleme bekliyor</option>
        <option value="APPROVED">Onaylandı</option>
        <option value="REJECTED">Reddedildi</option>
        <option value="FAILED">Hatalı</option>
      </select>
      <select name="published" value={draft.published} onChange={(event) => onDraft('published', event.target.value)} aria-label="Yayın durumu">
        <option value="">Yayın durumu</option>
        <option value="true">Yayında</option>
        <option value="false">Yayında değil</option>
      </select>
      <select name="themeId" value={draft.themeId} onChange={(event) => onDraft('themeId', event.target.value)} aria-label="Tema">
        <option value="">Tema</option>
        {themes.map((theme) => <option key={theme.id} value={theme.id}>{theme.label}</option>)}
      </select>
      <input name="grade" value={draft.grade} onChange={(event) => onDraft('grade', event.target.value)} placeholder="Derece" aria-label="Derece" />
      <select name="verified" value={draft.verified} onChange={(event) => onDraft('verified', event.target.value)} aria-label="Doğrulama">
        <option value="">Doğrulama</option>
        <option value="true">Doğrulandı</option>
        <option value="false">Doğrulanmadı</option>
      </select>
      <button type="submit">Ara</button>
    </form>
  );
}

export function HadithQuickFilters({
  active,
  summary,
  onSelect,
}: {
  active: string;
  summary: TranslationSummary | null;
  onSelect: (status: string) => void;
}) {
  return (
    <div className="hadith-chips" role="group" aria-label="Hızlı süzgeç">
      {chips.map((chip) => (
        <button key={chip.label} type="button" aria-pressed={active === chip.id} onClick={() => onSelect(chip.id)}>
          {chip.label} {formatCount(summary?.[chip.key])}
        </button>
      ))}
    </div>
  );
}
