export type ReadyNotice = {
  time: string;
  type: string;
  title: string;
  body: string;
  priority: string;
};

export const readyNotices: ReadyNotice[] = [
  {
    time: '09:00',
    type: 'DAILY_CONTENT',
    title: 'Bugün',
    body: '🌱 Bugün seni ve bebeğini neler bekliyor?',
    priority: '0',
  },
  {
    time: '10:00',
    type: 'WEEKLY_PREGNANCY',
    title: '{week}. hafta',
    body: '🤰 {week}. haftaya hoş geldin. Bebeğinin bu haftaki gelişimini keşfet.',
    priority: '0',
  },
  {
    time: '20:00',
    type: 'SPIRITUAL',
    title: 'Manevi yolculuk',
    body: '🤍 Bugünün manevi yolculuğunda sana eşlik edecek bir içerik var.',
    priority: '0',
  },
  {
    time: '21:00',
    type: 'CARE',
    title: 'Su',
    body: '💧 Biraz su içmeyi unutma.',
    priority: '0',
  },
  {
    time: '21:00',
    type: 'CARE',
    title: 'Kendine zaman',
    body: '🌿 Bugün kendine birkaç dakika ayırmaya ne dersin?',
    priority: '0',
  },
  {
    time: '21:00',
    type: 'CARE',
    title: 'Özen',
    body: '🤍 Kendine de bebeğin kadar özen göstermeyi unutma.',
    priority: '0',
  },
];
