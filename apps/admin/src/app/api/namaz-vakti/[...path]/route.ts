import { NextRequest, NextResponse } from 'next/server';

const allowed: Record<string, string[]> = {
 'articles': ['GET', 'POST'],
 'questions': ['GET'],
 'experts': ['GET'],
 'sources': ['GET', 'POST'],
};
export async function GET(req: NextRequest, ctx: { params: Promise<{ path: string[] }> }) { return forward(req, ctx, 'GET'); }
export async function POST(req: NextRequest, ctx: { params: Promise<{ path: string[] }> }) { return forward(req, ctx, 'POST'); }
export async function PATCH(req: NextRequest, ctx: { params: Promise<{ path: string[] }> }) { return forward(req, ctx, 'PATCH'); }

async function forward(req: NextRequest, ctx: { params: Promise<{ path: string[] }> }, method: string) {
 const { path } = await ctx.params;
 const key = path.join('/');
 if (!(allowed[key]?.includes(method) || (method === 'POST' && /^articles\/[0-9a-f-]{36}\/sources$/i.test(key)) || (method === 'PATCH' && /^sources\/[0-9a-f-]{36}\/verify$/i.test(key)) || (method === 'PATCH' && /^articles\/[0-9a-f-]{36}\/status$/i.test(key)))) {
  return NextResponse.json({ message: 'Unsupported operation' }, { status: 404 });
 }
 const bearer = req.headers.get('authorization');
 if (!bearer?.startsWith('Bearer ')) return NextResponse.json({ message: 'Authentication required' }, { status: 401 });
 const yonababyUrl = process.env.YONABABY_API_INTERNAL_URL;
 const namazUrl = process.env.NAMAZ_VAKTI_API_INTERNAL_URL;
 const adminKey = process.env.NAMAZ_ADMIN_API_KEY;
 if (!yonababyUrl || !namazUrl || !adminKey) return NextResponse.json({ message: 'Server integration not configured' }, { status: 503 });
 try {
  const session = await fetch(new URL('/api/v1/admin/access/session', yonababyUrl), {
   headers: { Authorization: bearer }, cache: 'no-store', signal: AbortSignal.timeout(6000),
  });
  if (!session.ok) return NextResponse.json({ message: 'Session denied' }, { status: session.status === 401 ? 401 : 403 });
  const data = await session.json() as { superAdmin?: boolean };
  if (data.superAdmin !== true) return NextResponse.json({ message: 'Super admin required' }, { status: 403 });
  const target = new URL('/v1/admin/content/' + key, namazUrl);
  const response = await fetch(target, {
   method, headers: { 'x-namaz-admin-key': adminKey, 'Content-Type': 'application/json' },
   body: method === 'GET' ? undefined : await req.text(),
   cache: 'no-store', signal: AbortSignal.timeout(10000),
  });
  const body = await response.text();
  return new NextResponse(body, { status: response.status, headers: { 'Content-Type': 'application/json', 'Cache-Control': 'no-store' } });
 } catch {
  return NextResponse.json({ message: 'Backend unavailable' }, { status: 502 });
 }
}
