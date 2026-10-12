import {
  PRENATAL_DISCLAIMER_EN,
  PRENATAL_DISCLAIMER_TR,
  prenatalBucket,
  prenatalPastWindow,
  prenatalWindow,
  type PrenatalBucket,
} from '@yonababy/shared';
import { prenatalGuideSlug } from '../guide/guide.links.js';
import type { PrenatalDefinition, PrenatalUserRow } from './prenatal.model.js';

export type PrenatalItemView = {
  id: string | null;
  definitionId: string | null;
  custom: boolean;
  titleTr: string;
  titleEn: string;
  descriptionTr: string | null;
  descriptionEn: string | null;
  category: string;
  testKind: string;
  recommendationType: string;
  screeningGroup: string | null;
  alternative: boolean;
  mandatory: false;
  sourceName: string | null;
  sourceUrl: string | null;
  guideSlug: string | null;
  guidelineVersion: string | null;
  windowStart: string | null;
  windowEnd: string | null;
  pastWindow: boolean;
  status: string;
  appointmentAt: string | null;
  completedAt: string | null;
  doctorName: string | null;
  hospitalName: string | null;
  notes: string | null;
  reminderEnabled: boolean;
  reminderAt: string | null;
  attachmentCount: number;
  bucket: PrenatalBucket | null;
};

export type PrenatalView = {
  pregnancyId: string | null;
  gestationalDay: number | null;
  week: number | null;
  day: number | null;
  disclaimerTr: string;
  disclaimerEn: string;
  upcoming: PrenatalItemView[];
  scheduled: PrenatalItemView[];
  completed: PrenatalItemView[];
  resultPending: PrenatalItemView[];
  doctorRecommended: PrenatalItemView[];
  calendar: PrenatalItemView[];
};

export function rowInScope(row: PrenatalUserRow, pregnancyId: string | null, rows: PrenatalUserRow[]): boolean {
  if (row.pregnancyId === pregnancyId) return true;
  if (row.pregnancyId != null || pregnancyId == null) return false;
  return !rows.some((item) => item.pregnancyId != null);
}

export function assemblePrenatal(
  definitions: PrenatalDefinition[],
  rows: PrenatalUserRow[],
  pregnancy: { id: string; startDate: string } | null,
  gestationalDay: number | null,
  today: string,
): PrenatalView {
  const pregnancyId = pregnancy?.id ?? null;
  const scoped = rows.filter((row) => rowInScope(row, pregnancyId, rows));
  const byDefinition = new Map<string, PrenatalUserRow>();
  for (const row of scoped) {
    if (row.definitionId) byDefinition.set(row.definitionId, row);
  }
  const templates = definitions
    .filter((item) => item.isActive)
    .sort((a, b) => a.sortOrder - b.sortOrder || a.code.localeCompare(b.code))
    .map((item) => viewDefinition(item, byDefinition.get(item.id) ?? null, pregnancy?.startDate ?? null, today));
  const custom = scoped
    .filter((row) => row.definitionId == null)
    .sort((a, b) => a.createdAt.localeCompare(b.createdAt))
    .map((row) => viewCustom(row, today));
  const calendar = [...templates, ...custom];
  return {
    pregnancyId,
    gestationalDay,
    week: gestationalDay == null ? null : Math.floor(gestationalDay / 7),
    day: gestationalDay == null ? null : gestationalDay % 7,
    disclaimerTr: PRENATAL_DISCLAIMER_TR,
    disclaimerEn: PRENATAL_DISCLAIMER_EN,
    upcoming: calendar.filter((item) => item.bucket === 'upcoming'),
    scheduled: calendar.filter((item) => item.bucket === 'scheduled'),
    completed: calendar.filter((item) => item.bucket === 'completed'),
    resultPending: calendar.filter((item) => item.bucket === 'result_pending'),
    doctorRecommended: calendar.filter((item) => item.bucket === 'doctor_recommended'),
    calendar,
  };
}

function viewDefinition(item: PrenatalDefinition, row: PrenatalUserRow | null, startDate: string | null, today: string): PrenatalItemView {
  const window = prenatalWindow(startDate, item.startDay, item.endDay);
  const status = row?.status ?? 'NOT_PLANNED';
  return {
    id: row?.id ?? null,
    definitionId: item.id,
    custom: false,
    titleTr: item.titleTr,
    titleEn: item.titleEn,
    descriptionTr: item.descriptionTr,
    descriptionEn: item.descriptionEn,
    category: item.category,
    testKind: item.testKind,
    recommendationType: item.recommendationType,
    screeningGroup: item.screeningGroup,
    alternative: item.screeningGroup != null,
    mandatory: false,
    sourceName: item.sourceName,
    sourceUrl: item.sourceUrl,
    guideSlug: prenatalGuideSlug(item.code),
    guidelineVersion: item.guidelineVersion,
    windowStart: window.start,
    windowEnd: window.end,
    pastWindow: prenatalPastWindow(today, window.end),
    status,
    appointmentAt: row?.appointmentAt ?? null,
    completedAt: row?.completedAt ?? null,
    doctorName: row?.doctorName ?? null,
    hospitalName: row?.hospitalName ?? null,
    notes: row?.notes ?? null,
    reminderEnabled: row?.reminderEnabled ?? false,
    reminderAt: row?.reminderAt ?? null,
    attachmentCount: row?.attachments.length ?? 0,
    bucket: prenatalBucket({ status, appointmentAt: row?.appointmentAt ?? null, windowStart: window.start, windowEnd: window.end, today }),
  };
}

function viewCustom(row: PrenatalUserRow, today: string): PrenatalItemView {
  return {
    id: row.id,
    definitionId: null,
    custom: true,
    titleTr: row.customTitle ?? '',
    titleEn: row.customTitle ?? '',
    descriptionTr: null,
    descriptionEn: null,
    category: 'custom',
    testKind: 'VISIT',
    recommendationType: 'DOCTOR_DECISION',
    screeningGroup: null,
    alternative: false,
    mandatory: false,
    sourceName: null,
    sourceUrl: null,
    guideSlug: null,
    guidelineVersion: null,
    windowStart: null,
    windowEnd: null,
    pastWindow: false,
    status: row.status,
    appointmentAt: row.appointmentAt,
    completedAt: row.completedAt,
    doctorName: row.doctorName,
    hospitalName: row.hospitalName,
    notes: row.notes,
    reminderEnabled: row.reminderEnabled,
    reminderAt: row.reminderAt,
    attachmentCount: row.attachments.length,
    bucket: prenatalBucket({ status: row.status, appointmentAt: row.appointmentAt, windowStart: null, windowEnd: null, today }),
  };
}
