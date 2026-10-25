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
  doc.rect(0, 0, w, h).fill('#FCF7F3');
  doc.rect(25, 25, w - 50, h - 50).lineWidth(1.2).strokeColor('#E0B8C4').stroke();
  doc.rect(35, 35, w - 70, h - 70).lineWidth(0.5).strokeColor('#F0D9DF').stroke();
  // Abstract botanical-style ornamentation: print friendly vector artwork.
  doc.save();
  doc.circle(w / 2, 222, 120).fill('#F9E7EC');
  doc.circle(w / 2, 222, 95).lineWidth(1).strokeColor('#C99DAF').stroke();
  for (let i = 0; i < 8; i += 1) {
    const angle = (i * Math.PI * 2) / 8;
    const x = w / 2 + Math.cos(angle) * 66;
    const y = 222 + Math.sin(angle) * 66;
    doc.ellipse(x, y, 13, 25).fill('#F0CDD8');
  }
  doc.circle(w / 2, 222, 31).fill('#FFFCFD');
  doc.restore();
  doc.font('Story').fillColor(fuchsia).fontSize(13)
    .text('Y O N A B A B Y', 70, 90, { width: w - 140, align: 'center' });
  doc.fillColor(muted).fontSize(12).text('BİR ÖMÜR SAKLANACAK HATIRALAR', 64, 370,
    { width: w - 128, align: 'center' });
  const title = book.title || 'Benim Hamilelik Hikâyem';
  doc.fillColor(ink).fontSize(33).text(title, 60, 422,
    { width: w - 120, align: 'center', lineGap: 7, height: 125, ellipsis: true });
  doc.fillColor(fuchsia).fontSize(19)
    .text(book.babyName?.trim() || 'Bebeğimin hikâyesi', 64, 565,
      { width: w - 128, align: 'center', height: 55, ellipsis: true });
  if (book.birthDate) {
    doc.fillColor(muted).fontSize(11).text(`Doğum tarihi · ${turkishDate(book.birthDate)}`,
      64, 625, { width: w - 128, align: 'center' });
  }
  doc.moveTo(185, h - 116).lineTo(w - 185, h - 116).lineWidth(1).strokeColor(blush).stroke();
  doc.fillColor(fuchsia).fontSize(12).text('Sevgiyle yazıldı ♡', 75, h - 100,
    { width: w - 150, align: 'center' });
}

function drawEmpty(doc: PDFKit.PDFDocument) {
  doc.fillColor(ink).fontSize(22).text('Henüz bir anın yok.');
  doc.moveDown(0.4);
  doc.fillColor(muted).fontSize(14).text('Hamilelik hikâyen, yazdığın anılarla burada toplanacak.', { width: contentWidth(doc) });
}

function drawSections(doc: PDFKit.PDFDocument, sections: StorySection[]): number {
  let skipped = 0;
  let first = true;
  sections.forEach((section) => {
    if (!first) doc.addPage();
    first = false;
    doc.font('Story');
    drawWeekOpening(doc, section.week);
    for (const entry of section.entries) {
      doc.addPage();
      doc.font('Story');
      if (entry.entryType === 'letter') {
        drawLetterPage(doc, entry);
      } else {
        drawMemoryPage(doc, entry);
      }
      for (const photo of entry.photos ?? []) {
        if (!drawPhoto(doc, photo)) skipped += 1;
        doc.moveDown(0.7);
      }
    }
  });
  return skipped;
}

function drawWeekOpening(doc: PDFKit.PDFDocument, week: number | null) {
  const w = doc.page.width;
  const h = doc.page.height;
  doc.rect(0, 0, w, h).fill(paper);
  doc.circle(w / 2, h / 2 - 60, 147).fill(wash);
  doc.circle(w / 2, h / 2 - 60, 125).lineWidth(1.5).strokeColor(blush).stroke();
  doc.fillColor(fuchsia).fontSize(12)
    .text('BEBEĞİMİN HİKÂYESİ', 70, 184, { width: w - 140, align: 'center', characterSpacing: 2 });
  doc.fillColor(ink).fontSize(34)
    .text(week == null ? 'Diğer Anılarım' : `${week}. Hafta`,
      75, h / 2 - 92, { width: w - 150, align: 'center' });
  doc.fillColor(muted).fontSize(14)
    .text('Birlikte büyüdüğümüz günlerden...', 90, h / 2 + 100,
      { width: w - 180, align: 'center' });
}

function drawMemoryPage(doc: PDFKit.PDFDocument, entry: StorySection['entries'][number]) {
  const w = contentWidth(doc);
  const x = doc.page.margins.left;
  const heading = entry.title?.trim() || 'Bir anım';
  const hasPhotos = (entry.photos?.length ?? 0) > 0;
  doc.rect(0, 0, doc.page.width, doc.page.height).fill(paper);
  doc.roundedRect(x, 56, w, 38, 12).fill(wash);
  doc.fillColor(fuchsia).fontSize(11)
    .text(hasPhotos ? 'FOTOĞRAFLI ANIM' : 'BEBEĞİME BİR HATIRA',
      x + 16, 68, { width: w - 32, characterSpacing: 1 });
  doc.fillColor(muted).fontSize(11).text(entryLine(entry), x, 120, { width: w });
  doc.fillColor(ink).fontSize(24).text(heading, x, 163,
    { width: w, lineGap: 6 });
  const separator = Math.max(215, doc.y + 14);
  if (separator > doc.page.height - 170) {
    doc.addPage();
    doc.font('Story');
    doc.y = 70;
  } else {
    doc.moveTo(x, separator).lineTo(x + w, separator).lineWidth(1).strokeColor(blush).stroke();
    doc.y = separator + 26;
  }
  doc.fillColor(ink).fontSize(12);
  if (entry.body.trim()) {
    doc.text(entry.body, x + 5, doc.y, { width: w - 10, lineGap: 7 });
  } else {
    doc.text('Bu anı bir fotoğrafla saklandı.', x + 5, doc.y, { width: w - 10 });
  }
  doc.moveDown(1.2);
}

function drawLetterPage(doc: PDFKit.PDFDocument, entry: StorySection['entries'][number]) {
  const pageWidth = doc.page.width;
  const pageHeight = doc.page.height;
  const x = doc.page.margins.left + 17;
  const width = contentWidth(doc) - 34;
  doc.rect(0, 0, pageWidth, pageHeight).fill('#FFFCF8');
  doc.roundedRect(35, 38, pageWidth - 70, pageHeight - 76, 14)
    .lineWidth(1).strokeColor('#E7C5CE').stroke();
  doc.fillColor(fuchsia).fontSize(12).text('BEBEĞİME MEKTUP', x, 87,
    { width, align: 'center', characterSpacing: 2 });
  doc.fillColor(muted).fontSize(10).text(entryLine(entry), x, 120,
    { width, align: 'center' });
  const heading = entry.title?.trim() || 'Canım bebeğim…';
  doc.fillColor(ink).fontSize(23).text(heading, x, 170,
    { width, align: 'center', height: 100, ellipsis: true });
  doc.moveTo(x + 75, 286).lineTo(x + width - 75, 286)
    .strokeColor(blush).lineWidth(1).stroke();
  doc.fillColor(ink).fontSize(13);
  doc.y = 315;
  if (entry.body.trim()) {
    // PDFKit automatically continues exceptionally long letters on additional pages.
    doc.text(entry.body, x, doc.y, { width, lineGap: 9, align: 'left' });
  } else {
    doc.text('Sevgili bebeğim…', x, doc.y, { width });
  }
  doc.moveDown(1.5);
  if (doc.y < doc.page.height - 160) {
    doc.fillColor(fuchsia).fontSize(12)
      .text('Sevgiyle, annen ♡', x, doc.y + 12, { width, align: 'right' });
  }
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
