import { describe, expect, it } from 'vitest';
import { dailyCategoryNeedsSource, dailySlotsConflict } from '@yonababy/shared';
import { dailyLibrary } from './daily-library.js';

const blocked = /teşhis|tedavi|doz|miligram|santimetre|şifa|günah|sevap|ayet|hadis|kesin sonuç/i;

describe('daily library', () => {
  const notes = dailyLibrary();

  it('publishes 250 ready daily notes without a source requirement', () => {
    expect(notes).toHaveLength(250);
    expect(new Set(notes.map((note) => note.title)).size).toBe(250);
    expect(new Set(notes.map((note) => note.body)).size).toBe(250);
    expect(new Set(notes.map((note) => note.publishDate)).size).toBe(250);
    expect(new Set(notes.map((note) => note.contentId)).size).toBe(250);
    expect(new Set(notes.map((note) => note.slotId)).size).toBe(250);
    expect(notes.every((note) => !dailyCategoryNeedsSource(note.category))).toBe(true);
    expect(notes.every((note) => note.weekStart === note.weekEnd && note.weekStart >= 0 && note.weekStart <= 41)).toBe(true);
    expect(notes.every((note) => !note.title.includes('<') && !note.body.includes('<') && !blocked.test(note.body))).toBe(true);
    expect(notes.every((note) => note.publishDate <= '2026-10-08')).toBe(true);
  });

  it('does not put two notes on the same day and category', () => {
    const conflict = notes.some((left, index) => notes.slice(index + 1).some((right) => dailySlotsConflict(
      { category: left.category, publishDate: left.publishDate, weekStart: left.weekStart, weekEnd: left.weekEnd },
      { category: right.category, publishDate: right.publishDate, weekStart: right.weekStart, weekEnd: right.weekEnd },
    )));
    expect(conflict).toBe(false);
  });
});
