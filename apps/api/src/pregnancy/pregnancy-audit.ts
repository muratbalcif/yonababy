export const PREGNANCY_STATUS = {
  active: 'active',
  closed: 'closed',
} as const;

export const PREGNANCY_AUDIT = {
  datesUpdated: 'pregnancy.dates_updated',
  closed: 'pregnancy.closed',
} as const;

export type PregnancyDates = {
  startDate: string;
  dueDate: string;
};

export function pregnancyDateAuditNote(previous: PregnancyDates, next: PregnancyDates): string {
  return JSON.stringify({
    startDate: { from: previous.startDate, to: next.startDate },
    dueDate: { from: previous.dueDate, to: next.dueDate },
  });
}

export function pregnancyCloseAuditNote(): string {
  return JSON.stringify({
    status: { from: PREGNANCY_STATUS.active, to: PREGNANCY_STATUS.closed },
  });
}

export function samePregnancyDates(left: PregnancyDates, right: PregnancyDates): boolean {
  return left.startDate === right.startDate && left.dueDate === right.dueDate;
}
