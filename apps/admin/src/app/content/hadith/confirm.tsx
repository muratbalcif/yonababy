import { confirmCopy } from './model';

export function HadithConfirm({
  action,
  busy,
  onCancel,
  onConfirm,
}: {
  action: 'approve' | 'reject' | 'publish' | 'retranslate';
  busy: boolean;
  onCancel: () => void;
  onConfirm: () => void;
}) {
  const copy = confirmCopy(action);
  return (
    <div className="modal-root hadith-confirm">
      <button type="button" className="modal-scrim" aria-label="Vazgeç" onClick={onCancel} />
      <div className="modal" role="alertdialog" aria-modal="true" aria-labelledby="hadith-confirm-title">
        <h2 id="hadith-confirm-title">{copy.title}</h2>
        <div className="row-actions">
          <button type="button" onClick={onCancel} disabled={busy}>Vazgeç</button>
          <button type="button" className={action === 'reject' ? 'danger-button' : 'primary'} onClick={onConfirm} disabled={busy}>{copy.confirm}</button>
        </div>
      </div>
    </div>
  );
}
