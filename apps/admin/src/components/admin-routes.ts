export type AdminSession = { superAdmin: boolean; permissions: string[] };

export type NavItem = {
  href: string;
  label: string;
  group: string;
};

export function navigation(session: AdminSession): NavItem[] {
  const can = (permission: string) => session.permissions.includes(permission);
  const notes = can('notifications.config.view')
    || can('notifications.devices.view')
    || can('notifications.send')
    || can('content.publish');
  const items: Array<NavItem & { show: boolean }> = [
    { group: 'Genel', href: '/', label: 'Genel bakış', show: true },
    { group: 'Genel', href: '/analytics', label: 'Analitik', show: can('analytics.view') },
    { group: 'İçerik', href: '/content', label: 'Haftalık gelişim', show: true },
    { group: 'İçerik', href: '/content/daily', label: 'Günlük içerik', show: true },
    { group: 'İçerik', href: '/content/spirit', label: 'Manevi yolculuk', show: true },
    { group: 'İçerik', href: '/content/intentions', label: 'Niyetler', show: true },
    { group: 'İçerik', href: '/content/hadith', label: 'Hadisler', show: true },
    { group: 'İçerik', href: '/content/baby-names', label: 'Bebek isimleri', show: true },
    { group: 'İçerik', href: '/content/hospital-bag', label: 'Doğum Çantası', show: session.superAdmin || can('content.view') || can('content.edit') },
    { group: 'İçerik', href: '/content/pregnancy-guide', label: 'Gebelik Rehberi', show: session.superAdmin || can('content.view') || can('content.edit') },
    { group: 'İçerik', href: '/content/prenatal-tests', label: 'Tahlil tanımları', show: session.superAdmin || can('content.view') || can('content.edit') },
    { group: 'Topluluk', href: '/forum', label: 'Forum', show: can('forum.view') },
    { group: 'Namaz Vakti', href: '/namaz-vakti', label: 'İçerik ve sorular', show: session.superAdmin },
    { group: 'Bildirimler', href: '/notifications', label: 'Genel bakış', show: notes },
    { group: 'Bildirimler', href: '/notifications?tab=devices', label: 'Cihazlar', show: can('notifications.devices.view') },
    { group: 'Bildirimler', href: '/notifications?tab=send', label: 'Gönder', show: can('notifications.send') || can('content.publish') },
    { group: 'Bildirimler', href: '/notifications?tab=history', label: 'Gelen Bildirimler', show: can('notifications.devices.view') || can('notifications.send') },
    { group: 'Bildirimler', href: '/notifications?tab=schedules', label: 'Program', show: can('notifications.config.view') },
    { group: 'Bildirimler', href: '/notifications?tab=settings', label: 'Ayarlar', show: can('notifications.config.view') },
    { group: 'Sistem', href: '/ads', label: 'Reklamlar', show: session.superAdmin || can('content.view') || can('content.publish') },
    { group: 'Sistem', href: '/deletion-requests', label: 'Silme talepleri', show: true },
    { group: 'Sistem', href: '/access', label: 'Roller ve yetkiler', show: can('permissions.manage') },
    { group: 'Sistem', href: '/access#super-admin', label: 'Super-admin', show: session.superAdmin },
  ];
  return items.filter((item) => item.show).map(({ href, label, group }) => ({ href, label, group }));
}

export function isCurrent(pathname: string, search: string, href: string): boolean {
  if (href.includes('#')) {
    return false;
  }
  const url = new URL(href, 'http://admin.local');
  if (url.pathname === '/content') {
    return pathname === '/content' || /^\/content\/\d+$/.test(pathname);
  }
  if (url.pathname === '/content/baby-names') {
    return pathname === '/content/baby-names' || pathname.startsWith('/content/baby-names/');
  }
  if (url.pathname !== pathname) {
    return false;
  }
  if (url.pathname === '/notifications') {
    const tab = url.searchParams.get('tab') ?? 'overview';
    const current = new URLSearchParams(search).get('tab') ?? 'overview';
    return tab === current;
  }
  return true;
}

export function crumbs(pathname: string, search: string): Array<{ href: string; label: string }> {
  const tab = new URLSearchParams(search).get('tab');
  if (pathname === '/') {
    return [{ href: '/', label: 'Genel bakış' }];
  }
  if (pathname === '/notifications') {
    const labels: Record<string, string> = {
      devices: 'Cihazlar',
      send: 'Gönder',
      history: 'Gelen Bildirimler',
      settings: 'Ayarlar',
      schedules: 'Program',
    };
    const trail = [{ href: '/notifications', label: 'Bildirimler' }];
    if (tab && labels[tab]) {
      trail.push({ href: `/notifications?tab=${tab}`, label: labels[tab] });
    }
    return trail;
  }
  const known: Record<string, string> = {
    '/content': 'Haftalık gelişim',
    '/content/daily': 'Günlük içerik',
    '/content/spirit': 'Manevi yolculuk',
    '/content/intentions': 'Niyetler',
    '/content/hadith': 'Hadisler',
    '/content/baby-names': 'Bebek isimleri',
    '/content/hospital-bag': 'Doğum Çantası',
    '/content/pregnancy-guide': 'Gebelik Rehberi',
    '/content/prenatal-tests': 'Tahlil tanımları',
    '/ads': 'Reklamlar',
    '/analytics': 'Analitik',
    '/forum': 'Forum',
    '/namaz-vakti': 'Namaz Vakti',
    '/deletion-requests': 'Silme talepleri',
    '/access': 'Roller ve yetkiler',
  };
  if (known[pathname]) {
    return [{ href: pathname, label: known[pathname] }];
  }
  if (pathname === '/content/baby-names/new') {
    return [
      { href: '/content/baby-names', label: 'Bebek isimleri' },
      { href: pathname, label: 'Yeni isim' },
    ];
  }
  if (/^\/content\/baby-names\/[^/]+$/.test(pathname)) {
    return [
      { href: '/content/baby-names', label: 'Bebek isimleri' },
      { href: pathname, label: 'İsim düzenle' },
    ];
  }
  if (/^\/content\/\d+$/.test(pathname)) {
    return [
      { href: '/content', label: 'Haftalık gelişim' },
      { href: pathname, label: `${pathname.split('/')[2]}. hafta` },
    ];
  }
  return [{ href: pathname, label: 'Yönetim' }];
}
