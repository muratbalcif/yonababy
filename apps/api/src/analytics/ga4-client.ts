import { GoogleAuth } from 'google-auth-library';
import { parseGa4Report, type DimensionRow } from './analytics-report.js';

const scope = 'https://www.googleapis.com/auth/analytics.readonly';

export class Ga4Error extends Error {
  constructor(readonly status: number) {
    super('ga4');
  }
}

export type Ga4Credentials = {
  clientEmail: string;
  privateKey: string;
  keyFile: string;
};

export interface Ga4Gateway {
  run(propertyId: string, requests: Array<Record<string, unknown>>): Promise<DimensionRow[][]>;
}

export class Ga4DataClient implements Ga4Gateway {
  constructor(
    private readonly credentials: Ga4Credentials,
    private readonly fetchImpl: typeof fetch = fetch,
  ) {}

  async run(propertyId: string, requests: Array<Record<string, unknown>>): Promise<DimensionRow[][]> {
    const token = await this.token();
    const reports: DimensionRow[][] = [];
    for (let index = 0; index < requests.length; index += 5) {
      const chunk = requests.slice(index, index + 5);
      const response = await this.fetchImpl(
        `https://analyticsdata.googleapis.com/v1beta/properties/${propertyId}:batchRunReports`,
        {
          method: 'POST',
          headers: {
            Accept: 'application/json',
            'Content-Type': 'application/json',
            Authorization: `Bearer ${token}`,
          },
          body: JSON.stringify({ requests: chunk }),
          signal: AbortSignal.timeout(15_000),
        },
      );
      if (!response.ok) {
        throw new Ga4Error(response.status);
      }
      const body = (await response.json()) as { reports?: unknown[] };
      reports.push(...(body.reports ?? []).map((report) => parseGa4Report(report)));
    }
    return reports;
  }

  private async token(): Promise<string> {
    const auth = new GoogleAuth({
      scopes: [scope],
      ...(this.credentials.clientEmail && this.credentials.privateKey
        ? { credentials: { client_email: this.credentials.clientEmail, private_key: this.credentials.privateKey } }
        : { keyFile: this.credentials.keyFile }),
    });
    const client = await auth.getClient();
    const access = await client.getAccessToken();
    if (!access.token) {
      throw new Ga4Error(401);
    }
    return access.token;
  }
}
