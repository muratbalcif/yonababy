import { allows } from '@yonababy/shared';
import { ApiError } from '../common/api-error.js';
import { PrismaService } from '../prisma/prisma.service.js';
import { loadAccess } from './prisma-access.store.js';

export async function assertStaffPermission(prisma: PrismaService, userId: string, permission: string): Promise<void> {
  const snapshot = await loadAccess(prisma, userId);
  if (!allows(snapshot, permission)) {
    throw new ApiError(403, 'forbidden', 'İçerik yetkisi yok. Sahte inceleyen kimliği açılmaz.');
  }
}
