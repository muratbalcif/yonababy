import { Suspense } from 'react';
import { Skeleton } from '@/components/ui/skeleton';
import { NotificationAdmin } from '@/features/notifications/notification-admin';

export default function NotificationPage() {
  return (
    <Suspense fallback={<section className="page"><Skeleton lines={5} /></section>}>
      <NotificationAdmin />
    </Suspense>
  );
}
