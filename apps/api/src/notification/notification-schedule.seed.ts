import type { PrismaService } from '../prisma/prisma.service.js';

export const developmentSchedules = [
  { time: '09:00', type: 'DAILY_CONTENT', title: 'Bugün', body: '🌱 Bugün seni ve bebeğini neler bekliyor?', priority: 40, enabled: true },
  { time: '13:00', type: 'WEEKLY_PREGNANCY', title: '{week}. hafta', body: '🤰 {week}. haftaya hoş geldin. Bebeğinin bu haftaki gelişimini keşfet.', priority: 30, enabled: true },
  { time: '18:00', type: 'SPIRITUAL', title: 'Manevi yolculuk', body: '🤍 Bugünün manevi yolculuğunda sana eşlik edecek bir içerik var.', priority: 20, enabled: true },
  { time: '21:00', type: 'CARE', title: 'Günlük hatırlatma', body: '🤍 Kendine de bebeğin kadar özen göstermeyi unutma.', priority: 10, enabled: false },
] as const;

export async function seedDevelopmentSchedules(prisma: PrismaService): Promise<number> {
  if (process.env.NODE_ENV === 'production') {
    return 0;
  }
  let written = 0;
  for (const row of developmentSchedules) {
    await prisma.notificationSchedule.upsert({
      where: { time_type: { time: row.time, type: row.type } },
      create: row,
      update: {},
    });
    written += 1;
  }
  return written;
}
