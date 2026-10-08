'use client';

import { useEffect, useRef } from 'react';
import { createPortal } from 'react-dom';
import {
  blank,
  formatCount,
  hadithActions,
  pageWindow,
  publicationBadge,
  sourceLabel,
  stamp,
  translationBadge,
  type HadithAccess,
  type HadithActionId,
  type HadithRow,
} from './model';

export function HadithTable({
  rows,
  access,
  menuId,
  menuStyle,
  onOpen,
  onMenu,
  onAction,
  onMenuClose,
}: {
  rows: HadithRow[];
  access: HadithAccess;
  menuId: string | null;
  menuStyle: { top: number; left: number } | null;
  onOpen: (id: string) => void;
  onMenu: (row: HadithRow, rect: DOMRect) => void;
  onAction: (id: string, action: HadithActionId) => void;
  onMenuClose: () => void;
}) {
  const menuRow = rows.find((row) => row.id === menuId) ?? null;
  return (
    <>
      <div className="data-table-wrap hadith-table-wrap">
        <table className="data hadith-table">
          <thead>
            <tr>
              <th>Hadis</th>
              <th>İngilizce</th>
              <th>Türkçe</th>
              <th>Çeviri</th>
              <th className="hadith-col-optional">Kaynak</th>
              <th>Durum</th>
              <th>Yayın</th>
              <th className="hadith-col-optional">Son Sync</th>
              <th aria-label="İşlemler" />
            </tr>
          </thead>
          <tbody>
            {rows.map((row) => {
              const translation = translationBadge(row.turkishTranslationStatus);
              const publication = publicationBadge(row.status, row.published);
              return (
                <tr key={row.id} className="is-clickable" onClick={() => onOpen(row.id)}>
                  <td>
                    <strong>{row.title}</strong>
                    <span className="cell-note">{blank(row.collection)}{row.hadithNumber ? ` · #${row.hadithNumber}` : ''}</span>
                  </td>
                  <td><span className="hadith-clip">{blank(row.englishText)}</span></td>
                  <td><span className="hadith-clip">{blank(row.turkishText)}</span></td>
                  <td>{sourceLabel(row.translationSource)}</td>
                  <td className="hadith-col-optional">{blank(row.source)}</td>
                  <td><span className={translation.className}>{translation.label}</span></td>
                  <td><span className={publication.className}>{publication.label}</span></td>
                  <td className="hadith-col-optional">{stamp(row.syncedAt)}</td>
                  <td>
                    <MenuButton pressed={menuId === row.id} onOpen={(rect) => onMenu(row, rect)} />
                  </td>
                </tr>
              );
            })}
          </tbody>
        </table>
      </div>
      <ul className="data-cards hadith-cards">
        {rows.map((row) => {
          const translation = translationBadge(row.turkishTranslationStatus);
          const publication = publicationBadge(row.status, row.published);
          return (
            <li key={row.id} className="hadith-card-row" onClick={() => onOpen(row.id)}>
              <div>
                <strong>{row.title}</strong>
                <p className="hadith-clip">{blank(row.turkishText ?? row.englishText)}</p>
                <p className="hadith-badges"><span className={translation.className}>{translation.label}</span><span className={publication.className}>{publication.label}</span></p>
              </div>
              <MenuButton pressed={menuId === row.id} onOpen={(rect) => onMenu(row, rect)} />
            </li>
          );
        })}
      </ul>
      {rows.length === 0 ? <p className="hadith-meta">Bu süzgeçte hadis yok.</p> : null}
      {menuRow && menuStyle ? <ActionMenu row={menuRow} access={access} style={menuStyle} onAction={onAction} onClose={onMenuClose} /> : null}
    </>
  );
}

function MenuButton({ pressed, onOpen }: { pressed: boolean; onOpen: (rect: DOMRect) => void }) {
  return (
    <button
      type="button"
      className="hadith-more"
      aria-label="İşlemler"
      aria-haspopup="menu"
      aria-expanded={pressed}
      onClick={(event) => {
        event.stopPropagation();
        onOpen(event.currentTarget.getBoundingClientRect());
      }}
    >
      ⋮
    </button>
  );
}

function ActionMenu({
  row,
  access,
  style,
  onAction,
  onClose,
}: {
  row: HadithRow;
  access: HadithAccess;
  style: { top: number; left: number };
  onAction: (id: string, action: HadithActionId) => void;
  onClose: () => void;
}) {
  const ref = useRef<HTMLDivElement>(null);
  useEffect(() => {
    function onPointer(event: MouseEvent) {
      const target = event.target;
      if (target instanceof Element && target.closest('.hadith-more')) {
        return;
      }
      if (target instanceof Node && ref.current?.contains(target)) {
        return;
      }
      onClose();
    }
    document.addEventListener('mousedown', onPointer);
    return () => document.removeEventListener('mousedown', onPointer);
  }, [onClose]);
  const items = hadithActions(row, access);
  return createPortal(
    <div ref={ref} className="hadith-menu" role="menu" style={{ top: style.top, left: style.left }}>
      {items.map((item) => (
        <button
          key={item.id}
          type="button"
          role="menuitem"
          className={item.id === 'reject' ? 'danger-button' : undefined}
          onClick={(event) => {
            event.stopPropagation();
            onAction(row.id, item.id);
          }}
        >
          {item.label}
        </button>
      ))}
    </div>,
    document.body,
  );
}

export function HadithPager({
  page,
  pageSize,
  total,
  onPage,
  onPageSize,
}: {
  page: number;
  pageSize: number;
  total: number;
  onPage: (page: number) => void;
  onPageSize: (size: number) => void;
}) {
  const pages = Math.max(1, Math.ceil(total / pageSize));
  const window = pageWindow(page, pages);
  return (
    <div className="hadith-pager">
      <label>Sayfa boyutu
        <select value={pageSize} onChange={(event) => onPageSize(Number(event.target.value))} aria-label="Sayfa boyutu">
          <option value={20}>20</option>
          <option value={50}>50</option>
          <option value={100}>100</option>
        </select>
      </label>
      <button type="button" onClick={() => onPage(page - 1)} disabled={page < 2} aria-label="Önceki sayfa">‹</button>
      {window[0] > 1 ? <button type="button" onClick={() => onPage(1)}>1</button> : null}
      {window[0] > 2 ? <span>…</span> : null}
      {window.map((number) => (
        <button key={number} type="button" aria-current={number === page ? 'page' : undefined} onClick={() => onPage(number)}>{number}</button>
      ))}
      {window[window.length - 1] < pages - 1 ? <span>…</span> : null}
      {window[window.length - 1] < pages ? <button type="button" onClick={() => onPage(pages)}>{pages}</button> : null}
      <button type="button" onClick={() => onPage(page + 1)} disabled={page >= pages} aria-label="Sonraki sayfa">›</button>
      <p className="hadith-meta">{formatCount(total)} kayıt</p>
    </div>
  );
}
