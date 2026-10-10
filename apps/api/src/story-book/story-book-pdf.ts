import { existsSync } from 'node:fs';
import { dirname, join } from 'node:path';
import { finished } from 'node:stream/promises';
import { fileURLToPath } from 'node:url';
import { Logger } from '@nestjs/common';
import { JOURNAL_MOOD_LABELS, type JournalMood } from '@yonababy/shared';
import PDFDocument from 'pdfkit';
import type { StoryPhoto, StorySection } from './story-book-order.js';

const ink = '#30262E';
const muted = '#746A71';
const fuchsia = '#8C306D';
const wash = '#F5E8F1';

export type StoryBookDocument = {
  title: string;
  babyName: string | null;
  birthDate: string | null;
  sections: StorySection[];
};

export function fittedPhoto(width: number, height: number, maxWidth: number, maxHeight: number): { width: number; height: number } {
  const safeWidth = width > 0 ? width : maxWidth;
  const safeHeight = height > 0 ? height : maxHeight;
  const scale = Math.min(1, maxWidth / safeWidth, maxHeight / safeHeight);
  return {
    width: Math.max(1, Math.round(safeWidth * scale)),
    height: Math.max(1, Math.round(safeHeight * scale)),
  };
}

export async function renderStoryBookPdf(book: StoryBookDocument): Promise<Buffer> {
  const doc = new PDFDocument({
    size: 'A4',
    bufferPages: true,
    margins: { top: 56, bottom: 64, left: 56, right: 56 },
    info: { Title: book.title, Author: 'yonababy' },
  });
  const chunks: Buffer[] = [];
  doc.on('data', (chunk: Buffer) => chunks.push(chunk));
  const done = finished(doc);
  doc.registerFont('Story', storyFontPath());
  doc.font('Story');
  drawCover(doc, book);
  doc.addPage();
  doc.font('Story');
  let skipped = 0;
  if (book.sections.length === 0) {
    drawEmpty(doc);
  } else {
    skipped = drawSections(doc, book.sections);
  }
  doc.addPage();
  doc.font('Story');
  drawClosing(doc, book.title);
  stampPages(doc);
  if (skipped > 0) {
    new Logger('StoryBookPdf').log(`story_book_photo_skipped count=${skipped}`);
  }
  doc.end();
  await done;
  return Buffer.concat(chunks);
}

function drawCover(doc: PDFKit.PDFDocument, book: StoryBookDocument) {
  doc.rect(0, 0, doc.page.width, 280).fill(wash);
  doc.fillColor(fuchsia).fontSize(14).text('yonababy', 56, 72);
  doc.fillColor(ink).fontSize(32).text(book.title, 56, 120, { width: 480 });
  let y = doc.y + 16;
  if (book.babyName) {
    doc.fillColor(fuchsia).fontSize(20).text(book.babyName, 56, y, { width: 480 });
    y = doc.y + 8;
  }
  if (book.birthDate) {
    doc.fillColor(muted).fontSize(14).text(`Doğum tarihi ${turkishDate(book.birthDate)}`, 56, y, { width: 480 });
  }
}

function drawEmpty(doc: PDFKit.PDFDocument) {
  doc.fillColor(ink).fontSize(22).text('Henüz bir anın yok.');
  doc.moveDown(0.4);
  doc.fillColor(muted).fontSize(14).text('Hamilelik hikâyen, yazdığın anılarla burada toplanacak.', { width: contentWidth(doc) });
}

function drawSections(doc: PDFKit.PDFDocument, sections: StorySection[]): number {
  let skipped = 0;
  sections.forEach((section, index) => {
    if (index > 0) {
      doc.moveDown(0.8);
    }
    keepTogether(doc, 72);
    doc.fillColor(fuchsia).fontSize(18).text(section.week == null ? 'Haftası yazılmamış' : `${section.week}. hafta`, { width: contentWidth(doc) });
    doc.moveDown(0.4);
    for (const entry of section.entries) {
      keepTogether(doc, 88);
      const title = entry.title?.trim();
      if (title) {
        doc.fillColor(ink).fontSize(15).text(title, { width: contentWidth(doc) });
        doc.moveDown(0.15);
      }
      doc.fillColor(muted).fontSize(11).text(entryLine(entry), { width: contentWidth(doc) });
      doc.moveDown(0.3);
      doc.fillColor(ink).fontSize(12).text(entry.body, { width: contentWidth(doc), lineGap: 3 });
      for (const photo of entry.photos ?? []) {
        if (!drawPhoto(doc, photo)) {
          skipped += 1;
        }
      }
      doc.moveDown(0.7);
    }
  });
  return skipped;
}

function drawPhoto(doc: PDFKit.PDFDocument, photo: StoryPhoto): boolean {
  if (!photoBytesFit(photo)) {
    return false;
  }
  const maxWidth = contentWidth(doc);
  const box = fittedPhoto(photo.width, photo.height, maxWidth, 280);
  const bottom = doc.page.height - doc.page.margins.bottom;
  if (doc.y + box.height > bottom) {
    doc.addPage();
    doc.font('Story');
  }
  const top = doc.y + 8;
  try {
    doc.image(Buffer.from(photo.bytes), doc.page.margins.left, top, { fit: [box.width, box.height] });
    doc.y = top + box.height;
    return true;
  } catch {
    doc.y = top - 8;
    return false;
  }
}

function photoBytesFit(photo: StoryPhoto): boolean {
  const bytes = photo.bytes;
  if (photo.mimeType === 'image/png') {
    return bytes.length > 8 && bytes[0] === 0x89 && bytes[1] === 0x50 && bytes[2] === 0x4e && bytes[3] === 0x47;
  }
  if (photo.mimeType === 'image/jpeg') {
    return bytes.length > 3 && bytes[0] === 0xff && bytes[1] === 0xd8;
  }
  return false;
}

function stampPages(doc: PDFKit.PDFDocument) {
  const range = doc.bufferedPageRange();
  for (let index = 0; index < range.count; index += 1) {
    doc.switchToPage(range.start + index);
    doc.font('Story').fontSize(10).fillColor(muted);
    doc.text(`Sayfa ${index + 1}`, doc.page.margins.left, doc.page.height - 40, {
      width: contentWidth(doc),
      height: 12,
      align: 'center',
      lineBreak: false,
    });
  }
}

function drawClosing(doc: PDFKit.PDFDocument, title: string) {
  doc.fillColor(fuchsia).fontSize(14).text(title, { width: contentWidth(doc) });
  doc.moveDown(0.6);
  doc.fillColor(ink).fontSize(16).text('Bu kitap burada kapanıyor.', { width: contentWidth(doc) });
  doc.moveDown(0.4);
  doc.fillColor(muted).fontSize(13).text('Anılar senin yazdığın metinle durur.', { width: contentWidth(doc) });
}

function entryLine(entry: StorySection['entries'][number]): string {
  const parts = [turkishDate(entry.entryDate)];
  if (entry.pregnancyWeek != null && entry.pregnancyDay != null) {
    parts.push(`${entry.pregnancyWeek}. hafta, ${entry.pregnancyDay}. gün`);
  } else if (entry.pregnancyWeek != null) {
    parts.push(`${entry.pregnancyWeek}. hafta`);
  }
  if (entry.mood) {
    parts.push(moodLabel(entry.mood));
  }
  return parts.join(' · ');
}

function moodLabel(mood: string): string {
  if (mood in JOURNAL_MOOD_LABELS) {
    return JOURNAL_MOOD_LABELS[mood as JournalMood];
  }
  return mood;
}

function keepTogether(doc: PDFKit.PDFDocument, needed: number) {
  const bottom = doc.page.height - doc.page.margins.bottom;
  if (doc.y + needed > bottom) {
    doc.addPage();
    doc.font('Story');
  }
}

function contentWidth(doc: PDFKit.PDFDocument): number {
  return doc.page.width - doc.page.margins.left - doc.page.margins.right;
}

function turkishDate(iso: string): string {
  const match = /^(\d{4})-(\d{2})-(\d{2})$/.exec(iso);
  if (!match) {
    return iso;
  }
  const months = ['Ocak', 'Şubat', 'Mart', 'Nisan', 'Mayıs', 'Haziran', 'Temmuz', 'Ağustos', 'Eylül', 'Ekim', 'Kasım', 'Aralık'];
  const month = Number(match[2]);
  const day = Number(match[3]);
  if (month < 1 || month > 12) {
    return iso;
  }
  return `${day} ${months[month - 1]} ${match[1]}`;
}

function storyFontPath(): string {
  const here = dirname(fileURLToPath(import.meta.url));
  const candidates = [
    join(here, '../../assets/fonts/NotoSans-Regular.ttf'),
    join(here, '../../../assets/fonts/NotoSans-Regular.ttf'),
  ];
  const found = candidates.find((path) => existsSync(path));
  if (!found) {
    throw new Error('story book font missing');
  }
  return found;
}
