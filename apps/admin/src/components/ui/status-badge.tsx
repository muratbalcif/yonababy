export function StatusBadge({
  active,
  activeLabel = 'Aktif',
  inactiveLabel = 'Pasif',
  tone,
  label,
}: {
  active?: boolean;
  activeLabel?: string;
  inactiveLabel?: string;
  tone?: 'ok' | 'wait' | 'bad';
  label?: string;
}) {
  const text = label ?? (active ? activeLabel : inactiveLabel);
  const kind = tone ?? (active ? 'ok' : undefined);
  return <span className={kind ? `badge badge-${kind}` : 'badge'}>{text}</span>;
}
