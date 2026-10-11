import { PRENATAL_REMINDER_BODY, PRENATAL_REMINDER_TITLE, prenatalReminderDue } from '@yonababy/shared';
import type { PrenatalDb } from './prenatal.db.js';

export class PrenatalReminderService {
  constructor(private readonly db: PrenatalDb) {}

  async dispatch(now: Date, publish: (input: { userId: string; userTestId: string; reminderAt: string }) => Promise<boolean>): Promise<number> {
    const due = await this.db.dueReminders(now);
    let sent = 0;
    for (const row of due) {
      if (!prenatalReminderDue(now, new Date(row.reminderAt), null)) continue;
      const created = await publish({
        userId: row.userId,
        userTestId: row.id,
        reminderAt: row.reminderAt,
      });
      if (created) {
        await this.db.markReminderSent(row.id, now);
        sent += 1;
      }
    }
    return sent;
  }
}

export const prenatalReminderCopy = {
  title: PRENATAL_REMINDER_TITLE,
  body: PRENATAL_REMINDER_BODY,
};
