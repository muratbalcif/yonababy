import { formatCount, stamp, syncBadgeClass, syncLabel, type ErrorSummary, type SyncCard } from './model';

export function HadithSourceCard({
  card,
  running,
  canEdit,
  showErrors,
  onSync,
  onToggleErrors,
}: {
  card: SyncCard | null;
  running: boolean;
  canEdit: boolean;
  showErrors: boolean;
  onSync: () => void;
  onToggleErrors: () => void;
}) {
  const width = card && card.total > 0 ? Math.min(100, Math.round((card.processed / card.total) * 100)) : 0;
  return (
    <section className="hadith-card">
      <div className="hadith-card-head">
        <div>
          <h2>Kaynak ve Senkronizasyon</h2>
          <p className="hadith-kicker">Quran Foundation · Hadiths by Ayah</p>
          <p className={syncBadgeClass(card)}>{syncLabel(card)}</p>
        </div>
        {canEdit ? <button type="button" className="primary" onClick={onSync} disabled={running}>Senkronize Et</button> : null}
      </div>
      <p className="hadith-meta">Son başarılı sync {stamp(card?.lastSuccessAt)} · Son deneme {stamp(card?.lastAttemptAt)}</p>
      {running ? (
        <div className="hadith-progress">
          <div className="progress" aria-hidden="true"><span style={{ width: `${width}%` }} /></div>
          <p>{formatCount(card?.processed ?? 0)} / {formatCount(card?.total ?? 0)} işlendi</p>
        </div>
      ) : null}
      <div className="hadith-stats">
        <Stat label="Toplam" value={card?.total} />
        <Stat label="İşlenen" value={card?.processed ?? 0} />
        <Stat label="Güncellenen" value={card?.updated} />
        <Stat label="Hatalı" value={card?.failed} />
        <Stat label="Türkçe eksik" value={card?.translationMissing} />
      </div>
      <p className="hadith-meta">
        Yeni {formatCount(card?.inserted ?? card?.created)} · Değişmedi {formatCount(card?.unchanged)} · Arapça {formatCount(card?.arabicSuccess)} · Türkçe {formatCount(card?.translationSuccess)}
      </p>
      {(card?.failed ?? 0) > 0 ? <button type="button" onClick={onToggleErrors}>{showErrors ? 'Hataları gizle' : 'Hataları gör'}</button> : null}
      {showErrors && card?.errorSummary ? <ErrorList summary={card.errorSummary} lastError={card.lastError} /> : null}
      {card?.lastError && (card.status === 'FAILED' || card.state === 'failed') ? <p className="status-error">{card.lastError}</p> : null}
    </section>
  );
}

function Stat({ label, value }: { label: string; value: number | null | undefined }) {
  return (
    <p className="hadith-stat">
      <span>{label}</span>
      <strong>{formatCount(value)}</strong>
    </p>
  );
}

function ErrorList({ summary, lastError }: { summary: ErrorSummary; lastError: string | null }) {
  const rows: Array<[string, number]> = [
    ['Geçersiz erişim belirteci', summary.invalid_access_token],
    ['Hız sınırı', summary.rate_limited],
    ['Kaynak hatası', summary.provider_error],
    ['Okuma hatası', summary.parse_error],
    ['Kayıt hatası', summary.database_error],
  ];
  return (
    <ul className="hadith-errors">
      {rows.map(([label, value]) => <li key={label}>{label}: {formatCount(value)}</li>)}
      {lastError ? <li>{lastError}</li> : null}
    </ul>
  );
}
