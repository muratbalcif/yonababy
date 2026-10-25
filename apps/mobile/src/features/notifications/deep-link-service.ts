import { router } from 'expo-router';
import { expoRouteForNotice } from '@yonababy/shared';

let pending: string | null = null;
let opened: string | null = null;
let ready = false;
let currentPath = '';

export function setNoticePath(path: string) {
  currentPath = path;
}

export function setNoticeRouterReady(isReady: boolean) {
  ready = isReady;
  if (isReady) {
    consumeNoticeLink();
  }
}

export function holdNoticeLink(url: string | null) {
  if (!url?.startsWith('nur://') || url === opened) {
    return;
  }
  pending = url;
  consumeNoticeLink();
}

export function handleNoticeLink(url: string) {
  holdNoticeLink(url);
}

function consumeNoticeLink() {
  const link = pending;
  if (!link || !ready) {
    return;
  }
  pending = null;
  opened = link;
  const path = expoRouteForNotice(link);
  if (currentPath === path) {
    return;
  }
  router.replace(path);
}
