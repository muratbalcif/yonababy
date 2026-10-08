export function Skeleton({ lines = 3, variant = 'text' }: { lines?: number; variant?: 'text' | 'table' }) {
  return (
    <div className={variant === 'table' ? 'skeleton skeleton-table' : 'skeleton'} aria-hidden="true">
      {Array.from({ length: lines }, (_, index) => <span key={index} />)}
    </div>
  );
}
