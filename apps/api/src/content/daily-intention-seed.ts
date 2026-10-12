import type { DailyIntentionCopy } from '@yonababy/shared';
import { planDailyIntentionSeed } from '@yonababy/shared';
import { MOTHER_BABY_INTENTION_LINES } from './daily-intention-mother.js';

const SOURCE = 'Özgün editoryal niyet';

const lines: Array<[string, string]> = [
  ['Yavaş bir başlangıç', 'Bugün acele etmeden ilerlemeyi niyet ediyorum.'],
  ['Kendime yer', 'Kendime kısa bir sessizlik ayırmayı niyet ediyorum.'],
  ['Yumuşaklık', 'Bugün kendime sert sözler söylememeyi niyet ediyorum.'],
  ['Bedeni dinlemek', 'Yorgunluğumu fark edip dinlenmeyi niyet ediyorum.'],
  ['Bir bardak su', 'Bugün bir bardak suyu yavaş içmeyi niyet ediyorum.'],
  ['Küçük bir güzellik', 'Gün içinde küçük bir güzelliği fark etmeyi niyet ediyorum.'],
  ['Sabır', 'Beklerken kendime sabırlı olmayı niyet ediyorum.'],
  ['Minnet', 'Bugün minnet duyduğum bir şeyi hatırlamayı niyet ediyorum.'],
  ['Durmak', 'Yorulduğumda durmayı niyet ediyorum.'],
  ['Birlikte', 'Bu günü bebeğimle sakin bir şekilde paylaşmayı niyet ediyorum.'],
  ['Merak', 'İçimden geçen soruyu yargılamadan duymayı niyet ediyorum.'],
  ['Küçük bir iş', 'Küçük bir işi bitirmeyi niyet ediyorum.'],
  ['Pencere kenarı', 'Pencere kenarında kısa bir ara vermeyi niyet ediyorum.'],
  ['İzin', 'Kendime bugünkü halim için izin vermeyi niyet ediyorum.'],
  ['Bir dilek', 'İçimdeki dileği tek bir cümleyle bırakmayı niyet ediyorum.'],
  ['Kısa yürüyüş', 'Kısa bir yürüyüşü kendime ayırmayı niyet ediyorum.'],
  ['Erken dinlenmek', 'Bu gece erken dinlenmeyi niyet ediyorum.'],
  ['Bir gülüş', 'Bir gülüşü ertelememeyi niyet ediyorum.'],
  ['Bilmediğim şey', 'Cevabını bilmediğim şeyi sakin taşımaya niyet ediyorum.'],
  ['Bir nefes', 'Ellerimi yıkarken bir nefes almayı niyet ediyorum.'],
  ['Ara vermek', 'Bugün kaygılı haberlere ara vermeyi niyet ediyorum.'],
  ['Sofrada', 'Bir öğünü acele etmeden yemeyi niyet ediyorum.'],
  ['İyi dilek', 'Sevdiğim birine içimden iyi dilek bırakmayı niyet ediyorum.'],
  ['Gözyaşı', 'Ağlamak istersem buna yer açmayı niyet ediyorum.'],
  ['Kendi tempom', 'Bugün kendime güvenli bir tempo seçmeyi niyet ediyorum.'],
  ['Bir satır', 'Aklımdakini bir satır olarak yazmayı niyet ediyorum.'],
  ['Yumuşak temas', 'Karnıma yumuşak bir temasla eşlik etmeyi niyet ediyorum.'],
  ['Sessiz dilek', 'Sözsüz bir dileği içimde tutmayı niyet ediyorum.'],
  ['Omuzları gevşetmek', 'Günün ortasında omuzlarımı gevşetmeyi niyet ediyorum.'],
  ['Akşamı kapatmak', 'Akşamı suçluluk duymadan kapatmayı niyet ediyorum.'],
  ['Yardım istemek', 'İhtiyacım olursa yardım istemeyi niyet ediyorum.'],
  ['Karşılaştırmamak', 'Kendimi başkasıyla ölçmemeyi niyet ediyorum.'],
  ['Bir renk', 'Bugün hoşuma giden bir rengi fark etmeyi niyet ediyorum.'],
  ['Kısa bir ezgi', 'Kısa bir ezgiyle nefesimi yavaşlatmayı niyet ediyorum.'],
  ['Gökyüzü', 'Gökyüzüne bir an bakmayı niyet ediyorum.'],
  ['Yumuşak söz', 'Bugün kullandığım sözleri yumuşatmayı niyet ediyorum.'],
  ['Bekleyiş', 'Sonucu hemen istememeyi niyet ediyorum.'],
  ['Üşüyünce', 'Üşüdüğümde üzerime bir şey almayı niyet ediyorum.'],
  ['Yükü paylaşmak', 'Bu yolu yalnız taşımamayı niyet ediyorum.'],
  ['Yarını bırakmak', 'Yarını bugünden tüketmemeyi niyet ediyorum.'],
];

const motherBaby: DailyIntentionCopy[] = MOTHER_BABY_INTENTION_LINES.map(([title, text], index) => ({
  id: `d17e0001-0000-4000-8000-${(index + 1).toString(16).padStart(12, '0')}`,
  title,
  text,
  publishDate: null,
  status: 'published',
  priority: 0,
  source: SOURCE,
}));

export const DAILY_INTENTION_SEEDS: DailyIntentionCopy[] = [
  ...lines.map(([title, text], index): DailyIntentionCopy => ({
    id: `d17e0000-0000-4000-8000-${(index + 1).toString(16).padStart(12, '0')}`,
    title,
    text,
    publishDate: null,
    status: 'published',
    priority: 0,
    source: SOURCE,
  })),
  ...motherBaby,
];

export function pendingDailyIntentionSeeds(existingIds: Iterable<string>): DailyIntentionCopy[] {
  return planDailyIntentionSeed(new Set(existingIds), DAILY_INTENTION_SEEDS);
}

type IntentionSeedStore = {
  dailyIntention: {
    findMany(args: { select: { id: true } }): Promise<Array<{ id: string }>>;
    create(args: { data: DailyIntentionCopy }): Promise<unknown>;
  };
};

export async function applyDailyIntentionSync(store: IntentionSeedStore): Promise<{ added: number; skipped: number; total: number }> {
  const existing = await store.dailyIntention.findMany({ select: { id: true } });
  const pending = pendingDailyIntentionSeeds(existing.map((row) => row.id));
  for (const row of pending) {
    await store.dailyIntention.create({ data: row });
  }
  return {
    added: pending.length,
    skipped: DAILY_INTENTION_SEEDS.length - pending.length,
    total: DAILY_INTENTION_SEEDS.length,
  };
}

export async function seedDailyIntentions(store: IntentionSeedStore): Promise<number> {
  if (process.env.NODE_ENV === 'production') {
    return 0;
  }
  const report = await applyDailyIntentionSync(store);
  return report.added;
}
