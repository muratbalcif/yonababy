import { WeekSizeAdminService } from './week-size-admin.service.js';
import type { SaveWeekSizeDto } from './week-size.dto.js';

type Row = Record<string, unknown> & { id: string; status: string; version: number; sources: Array<Record<string, unknown>> };

const draft: SaveWeekSizeDto = {
  comparisonName: 'Üzüm', lengthValue: 2.3, lengthMeasurementType: 'crown_rump', weightValue: 2,
  sourceName: 'Test kuruluşu', sourceUrl: 'https://example.test/size', accessedOn: '2026-12-12',
};

function setup(roles: Record<string, { roleKeys: string[]; granted: string[]; direct: string[] }>, rows: Row[] = []) {
  const matches = (row: Row, where: Record<string, unknown>) =>
    (where.id === undefined || (typeof where.id === 'string' ? row.id === where.id : row.id !== (where.id as { not: string }).not)) &&
    (where.week === undefined || row.week === where.week) &&
    (where.status === undefined || (typeof where.status === 'string' ? row.status === where.status : row.status !== 'archived')) &&
    (where.updatedAt === undefined || row.updatedAt === where.updatedAt);
  const tx = {
    content: {
      findMany: ({ where }: { where: Record<string, unknown> }) =>
        Promise.resolve(rows.filter((row) => matches(row, where)).sort((a, b) => b.version - a.version).map((row) => ({ ...row }))),
      create: ({ data }: { data: Record<string, unknown> & { sources: { create: Array<Record<string, unknown>> } } }) => {
        const row = { approvedById: null, ...data, id: `row-${rows.length}`, updatedAt: {}, sources: data.sources.create } as unknown as Row;
        rows.push(row);
        return Promise.resolve(row);
      },
      updateMany: ({ where, data }: { where: Record<string, unknown>; data: Record<string, unknown> }) => {
        const found = rows.filter((row) => matches(row, where));
        found.forEach((row) => Object.assign(row, data, { updatedAt: {} }));
        return Promise.resolve({ count: found.length });
      },
    },
    contentSource: {
      deleteMany: ({ where }: { where: { contentId: string } }) => {
        rows.find((row) => row.id === where.contentId)!.sources = [];
        return Promise.resolve();
      },
      createMany: ({ data }: { data: Array<Record<string, unknown> & { contentId: string }> }) => {
        data.forEach((source) => rows.find((row) => row.id === source.contentId)!.sources.push(source));
        return Promise.resolve();
      },
    },
    auditLog: { create: () => Promise.resolve(), findMany: () => Promise.resolve([]) },
  };
  const prisma = { ...tx, $transaction: (run: (client: typeof tx) => unknown) => run(tx) };
  vi.mocked(loadAccess).mockImplementation((_, userId) => Promise.resolve(roles[userId] as never));
  return { service: new WeekSizeAdminService(prisma as never), rows };
}

vi.mock('../access/prisma-access.store.js', () => ({ loadAccess: vi.fn() }));
const { loadAccess } = await import('../access/prisma-access.store.js');

const admin = { admin: { roleKeys: ['super-admin'], granted: [], direct: [] } };
const all = ['content.view', 'content.edit', 'content.review', 'content.approve', 'content.publish', 'content.archive'];

describe('week size editing', () => {
  it('carries a measurement from draft to published and keeps it live while a new draft is open', async () => {
    const { service, rows } = setup(admin);
    await service.save('admin', '9', draft);
    for (const action of ['submit', 'review', 'approve', 'publish']) await service.move('admin', '9', action);
    expect((await service.read('admin', '9')).published).toMatchObject({ lengthValue: 2.3, weightValue: 2, comparisonName: 'Üzüm' });

    await service.save('admin', '9', { ...draft, lengthValue: 2.4 });
    const open = await service.read('admin', '9');
    expect(open.current).toMatchObject({ status: 'draft', version: 2, lengthValue: 2.4 });
    expect(open.published).toMatchObject({ lengthValue: 2.3 });

    for (const action of ['submit', 'review', 'approve', 'publish']) await service.move('admin', '9', action);
    expect(rows.map((row) => row.status)).toEqual(['archived', 'published']);
  });

  it('refuses to submit an incomplete measurement', async () => {
    const { service } = setup(admin);
    await service.save('admin', '9', { ...draft, comparisonName: '', lengthValue: null, accessedOn: null });
    await expect(service.move('admin', '9', 'submit')).rejects.toThrow('Benzetme gerekli. Boy gerekli. Kaynağı kontrol ettiğin tarih gerekli.');
  });

  it('does not change a measurement under review', async () => {
    const { service } = setup(admin);
    await service.save('admin', '9', draft);
    await service.move('admin', '9', 'submit');
    await expect(service.save('admin', '9', draft)).rejects.toMatchObject({ status: 409 });
  });

  it('separates author, approver and publisher, and requires the permission', async () => {
    const staff = { roleKeys: [], granted: [], direct: all };
    const { service } = setup({ author: staff, approver: staff, reader: { roleKeys: [], granted: [], direct: ['content.view'] } });
    await expect(service.save('reader', '9', draft)).rejects.toMatchObject({ status: 403 });
    await service.save('author', '9', draft);
    await service.move('author', '9', 'submit');
    await service.move('approver', '9', 'review');
    await expect(service.move('author', '9', 'approve')).rejects.toMatchObject({ status: 403 });
    await service.move('approver', '9', 'approve');
    await expect(service.move('approver', '9', 'publish')).rejects.toMatchObject({ status: 403 });
    await service.move('author', '9', 'publish');
  });

  it('rejects unknown actions and weeks', async () => {
    const { service } = setup(admin);
    await expect(service.move('admin', '9', 'constructor')).rejects.toMatchObject({ status: 404 });
    await expect(service.read('admin', '42')).rejects.toMatchObject({ status: 400 });
  });
});
