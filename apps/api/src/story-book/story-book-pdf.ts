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
const wash = '#F7E9F0';
const blush = '#C99DAF';
const paper = '#FFFCFD';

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

export async function renderStoryBookPdf(book: StoryBookDocument, preview = false): Promise<Buffer> {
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
  if (preview) {
    doc.rect(0, doc.page.height - 270, doc.page.width, 155).fill('#FFFFFF');
    doc.fillColor(fuchsia).fontSize(20).text('ÖN İZLEME', 60, doc.page.height - 246, { width: doc.page.width - 120, align: 'center' });
    doc.fillColor(ink).fontSize(13).text('Bu sayfa kitabının kapak örneğidir. Tüm anıların, fotoğrafların ve haftalık hikâyen satın alma sonrasında PDF olarak sunulur.', 80, doc.page.height - 206, { width: doc.page.width - 160, align: 'center' });
    doc.end();
    await done;
    return Buffer.concat(chunks);
  }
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
  const w = doc.page.width;
  const h = doc.page.height;
  doc.rect(0, 0, w, h).fill(paper);
  doc.rect(0, 0, w, 18).fill(fuchsia);
  doc.circle(w - 48, 130, 145).fill(wash);
  doc.circle(w - 15, 145, 94).fill('#FBEFF4');
  doc.circle(65, h - 110, 105).fill(wash);
  doc.lineWidth(1.2).strokeColor(blush);
  doc.roundedRect(38, 38, w - 76, h - 76, 12).stroke();
  doc.fillColor(fuchsia).fontSize(16).text('YONABABY', 65, 84, { characterSpacing: 3 });
  doc.fillColor(muted).fontSize(10).text('ANILARLA BÜYÜYEN EN GÜZEL YOLCULUK', 65, 115, { width: 400, characterSpacing: 1 });
  doc.moveTo(65, 165).lineTo(190, 165).strokeColor(blush).stroke();
  doc.fillColor(ink).fontSize(38).text(book.title, 65, 200, { width: w - 130, lineGap: 12 });
  const y = Math.max(365, doc.y + 45);
  doc.fillColor(fuchsia).fontSize(24).text(book.babyName || 'Benim hikâyem', 65, y, { width: w - 130 });
  if (book.birthDate) {
    doc.fillColor(muted).fontSize(13).text(`Doğum tarihi  ·  ${turkishDate(book.birthDate)}`, 65, doc.y + 12, { width: w - 130 });
  }
  doc.fillColor(fuchsia).fontSize(14).text('Sevgiyle biriktirdiğim anılar...', 65, h - 180, { width: w - 130 });
  doc.moveTo(65, h - 120).lineTo(w - 65, h - 120).strokeColor(blush).stroke();
}

function drawEmpty(doc: PDFKit.PDFDocument) {
  doc.fillColor(ink).fontSize(22).text('Henüz bir anın yok.');
  doc.moveDown(0.4);
  doc.fillColor(muted).fontSize(14).text('Hamilelik hikâyen, yazdığın anılarla burada toplanacak.', { width: contentWidth(doc) });
}

function drawSections(doc: PDFKit.PDFDocument, sections: StorySection[]): number {
  let skipped = 0;
  doc.fillColor(fuchsia).fontSize(12).text('YONABABY  /  ANILARIM', { characterSpacing: 2 });
  doc.moveDown(1.2);
  sections.forEach((section, index) => {
    if (index > 0) doc.moveDown(1.3);
    keepTogether(doc, 115);
    const x = doc.page.margins.left;
    const y = doc.y;
    doc.roundedRect(x, y, contentWidth(doc), 48, 10).fill(wash);
    doc.fillColor(fuchsia).fontSize(21).text(section.week == null ? 'Diğer anılarım' : `${section.week}. Hafta`, x + 16, y + 11, { width: contentWidth(doc) - 32 });
    doc.y = y + 66;
    for (const entry of section.entries) {
      keepTogether(doc, 115);
      const left = doc.page.margins.left + 14;
      const width = contentWidth(doc) - 28;
      const top = doc.y;
      const title = entry.title?.trim();
      const heading = title || 'Bir anım';
      const headingHeight = doc.heightOfString(heading, { width });
      doc.roundedRect(doc.page.margins.left, top, contentWidth(doc), 8, 4).fill(wash);
      doc.y = top + 18;
      doc.fillColor(fuchsia).fontSize(15).text(heading, left, doc.y, { width });
      doc.moveDown(0.2);
      doc.fillColor(muted).fontSize(10).text(entryLine(entry), left, doc.y, { width });
      doc.moveDown(0.55);
      doc.fillColor(ink).fontSize(12).text(entry.body, left, doc.y, { width, lineGap: 5 });
      doc.moveDown(0.65);
      for (const photo of entry.photos ?? []) {
        if (!drawPhoto(doc, photo)) skipped += 1;
      }
      doc.moveDown(0.7);
      void headingHeight;
    }
  });
  return skipped;
}

function drawPhoto(doc: PDFKit.PDFDocument, photo: StoryPhoto): boolean {
  if (!photoBytesFit(photo)) {
    return false;
  }
  const maxWidth = contentWidth(doc);
  const aspect = photo.width > 0 && photo.height > 0 ? photo.width / photo.height : 1;
  const targetHeight = Math.min(350, maxWidth / Math.max(aspect, 0.1));
  const box = { width: Math.min(maxWidth, targetHeight * aspect), height: targetHeight };
  const bottom = doc.page.height - doc.page.margins.bottom;
  if (doc.y + box.height + 16 > bottom) {
    doc.addPage();
    doc.font('Story');
  }
  const top = doc.y + 8;
  try {
    doc.image(Buffer.from(photo.bytes), doc.page.margins.left + (maxWidth - box.width) / 2, top, { width: box.width, height: box.height });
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
  const w = doc.page.width;
  const h = doc.page.height;
  doc.rect(0, 0, w, h).fill(paper);
  doc.circle(w / 2, 245, 155).fill(wash);
  doc.circle(w / 2, 245, 120).strokeColor(blush).lineWidth(1.5).stroke();
  doc.fillColor(fuchsia).fontSize(12).text('YONABABY', 70, 125, { width: w - 140, align: 'center', characterSpacing: 3 });
  doc.fillColor(fuchsia).fontSize(23).text(title, 75, 225, { width: w - 150, align: 'center' });
  doc.fillColor(ink).fontSize(19).text('Her anı, sevgiyle yazılmış bir hikâye.', 75, 440, { width: w - 150, align: 'center' });
  doc.fillColor(muted).fontSize(13).text('Bu sayfalar, birlikte büyüdüğümüz günlerden kalan en güzel hatıramız.', 90, 510, { width: w - 180, align: 'center', lineGap: 6 });
  doc.moveTo(145, h - 145).lineTo(w - 145, h - 145).strokeColor(blush).stroke();
  doc.fillColor(fuchsia).fontSize(12).text('Sevgiyle, YonaBaby', 70, h - 120, { width: w - 140, align: 'center' });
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
