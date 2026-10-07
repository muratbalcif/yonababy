export function StatusBadge({ active, activeLabel = 'Aktif', inactiveLabel = 'Pasif' }: { active: boolean; activeLabel?: string; inactiveLabel?: string }) {
  return <span className={active ? 'badge badge-ok' : 'badge'}>{active ? activeLabel : inactiveLabel}</span>;
}
