'use client';

import { useState, type FormEvent } from 'react';
import { useRouter } from 'next/navigation';
import { getPublicApiBaseUrl } from '@/config/public-env';
import { storeAdminToken } from '@/features/content/content-api';

export default function LoginPage() {
  const router = useRouter();
  const [email, setEmail] = useState('');
  const [password, setPassword] = useState('');
  const [message, setMessage] = useState('');
  const [pending, setPending] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    setPending(true);
    setMessage('');
    try {
      const baseUrl = getPublicApiBaseUrl();
      if (!baseUrl) {
        throw new Error('NEXT_PUBLIC_API_URL tanımlı değil.');
      }
      const response = await fetch(`${baseUrl}/api/v1/auth/login`, {
        method: 'POST',
        headers: { 'Content-Type': 'application/json' },
        body: JSON.stringify({ email, password }),
      });
      const body = (await response.json()) as {
        message?: string;
        tokens?: { accessToken: string };
      };
      if (!response.ok || !body.tokens?.accessToken) {
        throw new Error(body.message ?? 'Giriş yapılamadı.');
      }
      storeAdminToken(body.tokens.accessToken);
      router.push('/content');
    } catch (caught: unknown) {
      setMessage(caught instanceof Error ? caught.message : 'Giriş yapılamadı.');
    } finally {
      setPending(false);
    }
  }

  return (
    <section>
      <h1>Yönetim girişi</h1>
      <p className="lede">İçerik yetkisi, kayıtlı bir kullanıcıya ayrıca tanımlanır. Giriş tek başına yayın hakkı vermez.</p>
      <form className="stack" onSubmit={(event) => void submit(event)}>
        <label>
          E-posta
          <input type="email" value={email} onChange={(event) => setEmail(event.target.value)} required />
        </label>
        <label>
          Parola
          <input
            type="password"
            value={password}
            onChange={(event) => setPassword(event.target.value)}
            required
          />
        </label>
        <button type="submit" disabled={pending}>
          {pending ? 'Giriş yapılıyor…' : 'Giriş yap'}
        </button>
        {message ? <p className="status status-error">{message}</p> : null}
      </form>
    </section>
  );
}
