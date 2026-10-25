export const GUIDE_TITLE = 'Doğum Öncesi Bakım Yönetim Rehberi';
export const GUIDE_PUBLISHER = 'T.C. Sağlık Bakanlığı Halk Sağlığı Genel Müdürlüğü';
export const GUIDE_URL = 'https://dosyahastane.saglik.gov.tr/Eklenti/620214/0/dogum-oncesi-bakim-yonetim-rehberi-2026pdf.pdf';
export const GUIDE_YEAR = 2026;
export const GUIDE_NUMBER = '1402';
export const GUIDE_VERIFIED_ON = '2026-10-12';
export const GUIDE_PLACE = 'Ankara';

export const GUIDE_NOTICE = [
  '## Genel bilgilendirme',
  'Bu yazı genel bilgilendirmedir. Tanı koymaz, tedavi başlatmaz ve size özel bir doz söylemez. Kaynak, sağlık çalışanları için yazılmış 2026 doğum öncesi bakım yönetim rehberidir. Rehber, değişmez bir hukuk kuralı olmadığını ve her gebenin kendi koşullarında değerlendirilmesi gerektiğini belirtir. Rehberin kaynak gösterilmesi, bu metnin Sağlık Bakanlığı tarafından onaylandığı anlamına gelmez. Uzman incelemesi tamamlanmadan yazı yayımlanmaz. Şiddetli kanama, nöbet, nefes darlığı, göğüs ağrısı veya bilincin değişmesi gibi acil bir belirti varsa sonraki randevuyu beklemeyin. 112’yi veya en yakın acil servisi arayın.',
].join('\n\n');

export function guideCitation(pageStart: number, pageEnd: number): string {
  const pages = pageStart === pageEnd ? `s. ${pageStart}` : `s. ${pageStart}-${pageEnd}`;
  return `${GUIDE_TITLE}, ${GUIDE_PUBLISHER}, Yayın No: ${GUIDE_NUMBER}, ${GUIDE_PLACE}, ${GUIDE_YEAR}, ${pages}.`;
}

export function wordCount(value: string): number {
  return value.trim().split(/\s+/).filter(Boolean).length;
}

export function readingMinutes(body: string): number {
  return Math.max(1, Math.round(wordCount(body) / 180));
}
