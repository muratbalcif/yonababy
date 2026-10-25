'use client';

import { FormEvent, useEffect, useState } from 'react';
import {
  blank,
  hadithActions,
  languageLabel,
  publicationBadge,
  sourceLabel,
  stamp,
  translationBadge,
  verse,
  type HadithAccess,
  type HadithActionId,
  type HadithDetail,
} from './model';

type Tab = 'ar' | 'en' | 'tr';

export function HadithDetailDrawer({
  detail,
  tab,
  access,
  busy,
  themes,
  onTab,
  onClose,
  onAction,
  onSave,
}: {
  detail: HadithDetail;
  tab: Tab;
  access: HadithAccess;
  busy: boolean;
  themes: Array<{ id: string; label: string }>;
  onTab: (tab: Tab) => void;
  onClose: () => void;
  onAction: (id: string, action: HadithActionId) => void;
  onSave: (event: FormEvent<HTMLFormElement>) => void;
}) {
  const translation = translationBadge(detail.turkishTranslationStatus);
  const publication = publicationBadge(detail.status, detail.published);
  const actions = hadithActions(detail, access).filter((item) => item.id !== 'detail' && item.id !== 'translation');
  useEffect(() => {
    const previous = document.body.style.overflow;
    document.body.style.overflow = 'hidden';
    return () => {
      document.body.style.overflow = previous;
    };
  }, []);
  return (
    <div className="drawer-root">
      <button type="button" className="drawer-scrim" aria-label="Detayı kapat" onClick={onClose} />
      <aside className="drawer hadith-drawer" role="dialog" aria-modal="true" aria-labelledby="hadith-drawer-title">
        <div className="hadith-drawer-body">
          <div className="drawer-head">
            <div>
              <h2 id="hadith-drawer-title">{detail.title}</h2>
              <p className="hadith-meta">Hadis #{blank(detail.hadithNumber)}</p>
            </div>
            <button type="button" onClick={onClose} aria-label="Kapat">×</button>
          </div>
          <p className="hadith-badges">
            <span className={translation.className}>{translation.label}</span>
            <span className={publication.className}>{publication.label}</span>
            <span className={detail.verified ? 'badge badge-ok' : 'badge badge-wait'}>{detail.verified ? 'Doğrulandı' : 'Doğrulama bekliyor'}</span>
          </p>
          <div className="tabs" role="tablist">
            <button type="button" role="tab" aria-selected={tab === 'ar'} onClick={() => onTab('ar')}>Arapça</button>
            <button type="button" role="tab" aria-selected={tab === 'en'} onClick={() => onTab('en')}>İngilizce</button>
            <button type="button" role="tab" aria-selected={tab === 'tr'} onClick={() => onTab('tr')}>Türkçe</button>
          </div>
          {tab === 'ar' ? <TextBlock title="Arapça Kaynak" text={detail.arabicText} arabic /> : null}
          {tab === 'en' ? <TextBlock title="İngilizce Kaynak" text={detail.englishText} /> : null}
          {tab === 'tr' ? (
            <>
              <TextBlock title="Google Türkçe Çeviri" text={detail.turkishText} />
              <p className="hadith-meta">Kaynak: {sourceLabel(detail.translationSource)} · Kaynak dil: {languageLabel(detail.translationSourceLanguage)} · Hedef dil: {languageLabel(detail.translationTargetLanguage)}</p>
              {detail.previousTurkishText ? <p className="hadith-meta">Önceki onaylı çeviri: {detail.previousTurkishText}</p> : null}
            </>
          ) : null}
          <dl className="facts">
            <div><dt>Koleksiyon</dt><dd>{blank(detail.collection)}</dd></div>
            <div><dt>Kitap</dt><dd>{blank(detail.book)}</dd></div>
            <div><dt>Bölüm</dt><dd>{blank(detail.chapterTitle ?? detail.chapter)}</dd></div>
            <div><dt>İlgili ayet</dt><dd>{detail.ayahLinks?.length ? detail.ayahLinks.map((link) => link.ayahKey).join(', ') : verse(detail.surahNumber, detail.ayahNumber)}</dd></div>
            <div><dt>Tema</dt><dd>{blank(detail.theme)}</dd></div>
            <div><dt>Derece</dt><dd>{blank(detail.grade)}</dd></div>
            <div><dt>Kaynak</dt><dd>{blank(detail.source)}</dd></div>
            <div><dt>Sağlayıcı</dt><dd>{blank(detail.provider)} · {blank(detail.providerId)}</dd></div>
            <div><dt>Son sync</dt><dd>{stamp(detail.syncedAt)}</dd></div>
          </dl>
          {access.edit ? <EditorialForm detail={detail} themes={themes} busy={busy} onSave={onSave} /> : null}
        </div>
        <div className="hadith-drawer-actions">
          {actions.map((item) => (
            <button
              key={item.id}
              type="button"
              className={item.id === 'approve' || item.id === 'publish' ? 'primary' : item.id === 'reject' ? 'danger-button' : undefined}
              disabled={busy}
              onClick={() => onAction(detail.id, item.id)}
            >
              {item.label}
            </button>
          ))}
        </div>
      </aside>
    </div>
  );
}

function TextBlock({ title, text, arabic }: { title: string; text: string | null | undefined; arabic?: boolean }) {
  return (
    <section>
      <h3>{title}</h3>
      <p className={arabic ? 'cell-arabic' : undefined}>{blank(text)}</p>
    </section>
  );
}

function EditorialForm({
  detail,
  themes,
  busy,
  onSave,
}: {
  detail: HadithDetail;
  themes: Array<{ id: string; label: string }>;
  busy: boolean;
  onSave: (event: FormEvent<HTMLFormElement>) => void;
}) {
  const [open, setOpen] = useState(false);
  return (
    <form key={detail.updatedAt ?? detail.id} className="stack" onSubmit={onSave}>
      <button type="button" onClick={() => setOpen((value) => !value)}>{open ? 'Düzenlemeyi gizle' : 'Tema ve metni düzenle'}</button>
      {open ? (
        <>
          <label>Tema
            <select name="themeId" defaultValue={detail.themeId ?? ''}>
              <option value="">Seçilmedi</option>
              {themes.map((theme) => <option key={theme.id} value={theme.id}>{theme.label}</option>)}
            </select>
          </label>
          <label>Gebelik haftası
            <input name="week" type="number" min={0} max={42} defaultValue={detail.pregnancyWeek ?? ''} />
          </label>
          <label>Türkçe metin
            <textarea name="turkishText" rows={4} defaultValue={detail.turkishText ?? ''} />
          </label>
          <label>Çevirmen
            <input name="turkishTranslator" defaultValue={detail.turkishTranslator ?? ''} />
          </label>
          <label>Çeviri kaynağı
            <input name="translationSource" defaultValue={detail.translationSource ?? ''} />
          </label>
          <label>Çeviri notu
            <input name="translationNote" defaultValue={detail.translationNote ?? ''} />
          </label>
          <label>Öncelik
            <input name="priority" type="number" min={0} max={100} defaultValue={detail.priority} />
          </label>
          <button type="submit" disabled={busy}>Kaydet</button>
        </>
      ) : null}
    </form>
  );
}
