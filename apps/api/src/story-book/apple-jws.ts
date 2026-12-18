import { X509Certificate } from 'node:crypto';
import { compactVerify, decodeProtectedHeader } from 'jose';
import { APPLE_ROOT_G3_PEM } from './apple-root-g3.js';

const LEAF_OID = Buffer.from('2a864886f76364060b01', 'hex');
const INTERMEDIATE_OID = Buffer.from('2a864886f76364060201', 'hex');
const DATE_SKEW_MS = 60_000;

export type AppleSignedTransaction = {
  bundleId: string;
  productId: string;
  transactionId: string;
  environment: 'Sandbox' | 'Production';
  revoked: boolean;
};

export function verifyAppleSignedTransaction(
  jws: string,
  roots: readonly string[] = [APPLE_ROOT_G3_PEM],
): Promise<AppleSignedTransaction | null> {
  return verify(jws, roots).catch(() => null);
}

async function verify(jws: string, roots: readonly string[]): Promise<AppleSignedTransaction | null> {
  const header = decodeProtectedHeader(jws);
  const chain = header.x5c;
  if (header.alg !== 'ES256' || !Array.isArray(chain) || chain.length !== 3) {
    return null;
  }
  const leaf = readCert(chain[0]);
  const intermediate = readCert(chain[1]);
  if (!leaf || !intermediate || !intermediate.ca) {
    return null;
  }
  if (!leaf.raw.includes(LEAF_OID) || !intermediate.raw.includes(INTERMEDIATE_OID)) {
    return null;
  }
  const anchored = roots.some((pem) => {
    try {
      const root = new X509Certificate(pem);
      return intermediate.verify(root.publicKey) && sameName(intermediate.issuer, root.subject);
    } catch {
      return false;
    }
  });
  if (!anchored || !leaf.verify(intermediate.publicKey) || !sameName(leaf.issuer, intermediate.subject)) {
    return null;
  }
  const verified = await compactVerify(jws, leaf.publicKey);
  const payload = JSON.parse(Buffer.from(verified.payload).toString('utf8')) as {
    bundleId?: unknown;
    productId?: unknown;
    transactionId?: unknown;
    environment?: unknown;
    type?: unknown;
    revocationDate?: unknown;
    signedDate?: unknown;
  };
  if (payload.type !== 'Non-Consumable') {
    return null;
  }
  if (payload.environment !== 'Sandbox' && payload.environment !== 'Production') {
    return null;
  }
  if (typeof payload.bundleId !== 'string' || typeof payload.productId !== 'string' || typeof payload.transactionId !== 'string') {
    return null;
  }
  const signedAt = typeof payload.signedDate === 'number' ? payload.signedDate : Date.now();
  if (!covers(leaf, signedAt) || !covers(intermediate, signedAt)) {
    return null;
  }
  return {
    bundleId: payload.bundleId,
    productId: payload.productId,
    transactionId: payload.transactionId,
    environment: payload.environment,
    revoked: typeof payload.revocationDate === 'number',
  };
}

function readCert(value: string | undefined): X509Certificate | null {
  if (!value) {
    return null;
  }
  try {
    return new X509Certificate(Buffer.from(value, 'base64'));
  } catch {
    return null;
  }
}

function sameName(left: string, right: string): boolean {
  return left.replace(/\s/g, '') === right.replace(/\s/g, '');
}

function covers(cert: X509Certificate, at: number): boolean {
  const from = Date.parse(cert.validFrom);
  const to = Date.parse(cert.validTo);
  return Number.isFinite(from) && Number.isFinite(to) && from <= at + DATE_SKEW_MS && to >= at - DATE_SKEW_MS;
}
