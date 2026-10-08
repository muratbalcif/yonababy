'use client';

import { useState } from 'react';
import { adminRequest, describeAdminError } from '@/features/content/content-api';

export function PublishAllButton({ onPublished }: { onPublished: (published: number) => void }) {
  const [open, setOpen] = useState(false);
  const [busy, setBusy] = useState(false);
  const [error, setError] = useState('');

  async function confirm() {
    setBusy(true);
    setError('');
    try {
      const result = await adminRequest<{ published: number }>('/admin/quran/hadith/publish', { method: 'POST' });
      setOpen(false);
      onPublished(result.published);
    } catch (caught) {
      setError(describeAdminError(caught));
    } finally {
      setBusy(false);
    }
  }

  return (
    <>
      <button type="button" className="primary" onClick={() => { setError(''); setOpen(true); }} disabled={busy}>Hadislerin hepsini yayınla</button>
      {open ? (
        <div className="modal-root hadith-confirm">
          <button type="button" className="modal-scrim" aria-label="Vazgeç" onClick={() => setOpen(false)} />
          <div className="modal" role="alertdialog" aria-modal="true" aria-labelledby="hadith-publish-all-title">
            <h2 id="hadith-publish-all-title">Yayın koşullarını karşılayan hadisler yayına alınsın mı?</h2>
            <p className="hadith-meta">Çevirisi onaylanmamış, doğrulanmamış veya kaynağı olmayan kayıtlar yayına çıkmaz.</p>
            {error ? <p className="status-error">{error}</p> : null}
            <div className="row-actions">
              <button type="button" onClick={() => setOpen(false)} disabled={busy}>Vazgeç</button>
              <button type="button" className="primary" onClick={() => void confirm()} disabled={busy}>Yayınla</button>
            </div>
          </div>
        </div>
      ) : null}
    </>
  );
}
