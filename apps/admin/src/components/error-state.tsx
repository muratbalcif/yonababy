type ErrorStateProps = {
  title?: string;
  message?: string;
  onRetry?: () => void;
};

export function ErrorState({ title = 'Bir sorun oluştu', message = 'Veriler yüklenemedi.', onRetry }: ErrorStateProps) {
  return (
    <div className="empty" role="alert">
      <h2>{title}</h2>
      <p>{message}</p>
      {onRetry ? (
        <button type="button" onClick={onRetry}>Yeniden dene</button>
      ) : null}
    </div>
  );
}
