import { PrismaPg } from '@prisma/adapter-pg';
import { spiritualNoticeContentId } from '@yonababy/shared';
import { PrismaClient } from '../generated/prisma/client.js';
import { DailyIntentionService } from './daily-intention.service.js';
import { DAILY_INTENTION_SEEDS, seedDailyIntentions } from './daily-intention-seed.js';
import { utcDate } from './daily.service.js';

const databaseUrl = 'postgresql://yonababy:yonababy@127.0.0.1:55432/yonababy';
const database = new URL(databaseUrl);
if (database.hostname !== '127.0.0.1' || database.port !== '55432' || database.pathname !== '/yonababy') {
  throw new Error('Niyet testi yalnız yerel test veritabanını kullanır.');
}

const birthContentId = '44444444-0000-4000-8000-000000000003';

describe('daily intention on the local test database', () => {
  const prisma = new PrismaClient({ adapter: new PrismaPg({ connectionString: databaseUrl }) });
  const intentions = new DailyIntentionService(prisma as never);

  afterAll(async () => {
    await prisma.$disconnect();
  });

  it('keeps the migration, seeds once, and does not overwrite an edited text', async () => {
    const applied = await prisma.$queryRaw<Array<{ name: string }>>`
      SELECT migration_name AS name FROM _prisma_migrations WHERE migration_name = '20261010003000_daily_intention'
    `;
    expect(applied).toHaveLength(1);
    const store = {
      dailyIntention: {
        findMany: () => prisma.dailyIntention.findMany({ select: { id: true } }),
        create: ({ data }: { data: (typeof DAILY_INTENTION_SEEDS)[number] }) => prisma.dailyIntention.create({
          data: {
            id: data.id,
            title: data.title,
            text: data.text,
            publishDate: null,
            status: data.status,
            priority: data.priority,
            source: data.source,
          },
        }),
      },
    };
    await seedDailyIntentions(store);
    const second = await seedDailyIntentions(store);
    expect(second).toBe(0);
    const seeded = await prisma.dailyIntention.count({ where: { id: { in: DAILY_INTENTION_SEEDS.map((row) => row.id) } } });
    expect(seeded).toBe(240);
    const sample = DAILY_INTENTION_SEEDS[0];
    if (!sample) {
      throw new Error('Seed boş.');
    }
    const current = await prisma.dailyIntention.findUnique({ where: { id: sample.id } });
    await prisma.dailyIntention.update({ where: { id: sample.id }, data: { text: 'Düzenlenmiş niyet metni' } });
    await seedDailyIntentions(store);
    const edited = await prisma.dailyIntention.findUnique({ where: { id: sample.id } });
    expect(edited?.text).toBe('Düzenlenmiş niyet metni');
    await prisma.dailyIntention.update({ where: { id: sample.id }, data: { text: current?.text ?? sample.text } });
    const birth = await prisma.dailyIntention.findUnique({ where: { id: birthContentId } });
    expect(birth).toBeNull();
  });

  it('locks the day, refreshes to another intention, and keeps that id for the notice', async () => {
    const user = await prisma.user.findFirst({ select: { id: true } });
    expect(user?.id).toBeTruthy();
    const userId = user?.id ?? '';
    const date = '2026-10-10';
    const nextDate = '2026-10-11';
    const saved = await prisma.dailyIntentionAssignment.findMany({
      where: { userId, localDate: { in: [utcDate(date), utcDate(nextDate)] } },
    });
    await prisma.dailyIntentionAssignment.deleteMany({
      where: { userId, localDate: { in: [utcDate(date), utcDate(nextDate)] } },
    });
    try {
      const first = await intentions.today(userId, date);
      expect(first?.id).toBeTruthy();
      const locked = await prisma.dailyIntentionAssignment.findUnique({
        where: { userId_localDate: { userId, localDate: utcDate(date) } },
      });
      expect(locked?.intentionId).toBe(first?.id);
      expect((await intentions.today(userId, date))?.id).toBe(first?.id);
      const refreshed = await intentions.refresh(userId, first?.id, date);
      expect(refreshed.id).not.toBe(first?.id);
      const after = await prisma.dailyIntentionAssignment.findUnique({
        where: { userId_localDate: { userId, localDate: utcDate(date) } },
      });
      expect(after?.intentionId).toBe(refreshed.id);
      expect((await intentions.today(userId, date))?.id).toBe(refreshed.id);
      const next = await intentions.today(userId, nextDate);
      expect(next?.id).toBeTruthy();
      expect(spiritualNoticeContentId(after?.intentionId ?? null, {
        prayer: 'prayer',
        reading: 'verse',
        reflection: 'note',
        dhikr: 'dhikr',
      })).toBe(refreshed.id);
      expect(spiritualNoticeContentId(null, {
        prayer: 'prayer',
        reading: null,
        reflection: null,
        dhikr: null,
      })).toBe('prayer');
    } finally {
      await prisma.dailyIntentionAssignment.deleteMany({
        where: { userId, localDate: { in: [utcDate(date), utcDate(nextDate)] } },
      });
      if (saved.length > 0) {
        await prisma.dailyIntentionAssignment.createMany({ data: saved });
      }
    }
  });
});
