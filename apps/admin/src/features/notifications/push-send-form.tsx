'use client';

import { useState, type FormEvent } from 'react';
import { adminRequest, describeAdminError } from '@/features/content/content-api';

const links = [
  { value: 'nur://notifications', label: 'Gelen kutusu' },
  { value: 'nur://home', label: 'Ana sayfa' },
  { value: 'nur://subscription', label: 'Abonelik' },
  { value: 'nur://profile', label: 'Profil' },
  { value: 'custom', label: 'Başka nur:// bağlantısı' },
];

type Audience = 'all' | 'user' | 'week';

export function PushSendForm() {
  const [title, setTitle] = useState('');
  const [body, setBody] = useState('');
  const [linkChoice, setLinkChoice] = useState(links[0].value);
  const [customLink, setCustomLink] = useState('nur://');
  const [audience, setAudience] = useState<Audience>('user');
  const [userId, setUserId] = useState('');
  const [week, setWeek] = useState('0');
  const [pending, setPending] = useState(false);
  const [message, setMessage] = useState('');
  const [failed, setFailed] = useState(false);

  async function submit(event: FormEvent) {
    event.preventDefault();
    const cleanTitle = title.trim();
    const cleanBody = body.trim();
    const deepLink = linkChoice === 'custom' ? customLink.trim() : linkChoice;
    if (!cleanTitle || cleanTitle.length > 120 || !cleanBody || cleanBody.length > 500) {
      setFailed(true);
      setMessage('Başlık en fazla 120, metin en fazla 500 karakter olmalıdır.');
      return;
    }
    if (!isNurLink(deepLink)) {
      setFailed(true);
      setMessage('Bağlantı nur:// ile başlamalıdır.');
      return;
    }
    if (audience === 'user' && !isUuid(userId.trim())) {
      setFailed(true);
      setMessage('Kullanıcı kimliği geçerli bir UUID olmalıdır.');
      return;
    }
    const weekNumber = Number(week);
    if (audience === 'week' && (week.trim() === '' || !Number.isInteger(weekNumber) || weekNumber < 0 || weekNumber > 41)) {
      setFailed(true);
      setMessage('Hafta 0 ile 41 arasında olmalıdır.');
      return;
    }
    if (audience === 'all' && !window.confirm('Bu bildirim silinmemiş tüm kullanıcılara gider. Gönderilsin mi?')) {
      return;
    }
    setPending(true);
    setMessage('');
    try {
      const result = await adminRequest<{ count: number }>('/notifications/admin', {
        method: 'POST',
        body: JSON.stringify({
          title: cleanTitle,
          body: cleanBody,
          deepLink,
          ...(audience === 'user' ? { userId: userId.trim() } : {}),
          ...(audience === 'week' ? { week: weekNumber } : {}),
        }),
      });
      setFailed(false);
      setMessage(`${result.count} kullanıcı için denendi. Aynı başlık bugün yinelenmez. Tür veya kullanıcı tercihi kapalıysa kayıt yazılmaz.`);
      setTitle('');
      setBody('');
    } catch (error) {
      setFailed(true);
      setMessage(describeAdminError(error));
    } finally {
      setPending(false);
    }
  }

  return (
    <form className="panel stack" onSubmit={submit}>
      <h2>Push gönder</h2>
      <p>Sistem bildirimi olarak gider. Yayın yetkisi gerekir. Güvenlik ve hesap bildirimlerinin yerine geçmez.</p>
      <label>Başlık
        <input value={title} maxLength={120} onChange={(event) => setTitle(event.target.value)} required />
      </label>
      <label>Metin
        <textarea value={body} maxLength={500} rows={4} onChange={(event) => setBody(event.target.value)} required />
      </label>
      <label>Açılacak yer
        <select value={linkChoice} onChange={(event) => setLinkChoice(event.target.value)}>
          {links.map((item) => <option key={item.value} value={item.value}>{item.label}</option>)}
        </select>
      </label>
      {linkChoice === 'custom' ? (
        <label>Bağlantı
          <input value={customLink} onChange={(event) => setCustomLink(event.target.value)} />
        </label>
      ) : null}
      <label>Kime
        <select value={audience} onChange={(event) => setAudience(event.target.value as Audience)}>
          <option value="user">Tek kullanıcı</option>
          <option value="week">Gebelik haftası</option>
          <option value="all">Tüm kullanıcılar</option>
        </select>
      </label>
      {audience === 'user' ? (
        <label>Kullanıcı kimliği
          <input value={userId} onChange={(event) => setUserId(event.target.value)} autoComplete="off" />
        </label>
      ) : null}
      {audience === 'week' ? (
        <label>Hafta
          <input type="number" min={0} max={41} value={week} onChange={(event) => setWeek(event.target.value)} />
        </label>
      ) : null}
      <button type="submit" disabled={pending}>{pending ? 'Gönderiliyor' : 'Gönder'}</button>
      {message ? <p className={failed ? 'status-error' : 'status'}>{message}</p> : null}
    </form>
  );
}

function isNurLink(value: string): boolean {
  return value.startsWith('nur://') && value.length >= 8 && !/\s/.test(value) && !value.slice('nur://'.length).includes('://');
}

function isUuid(value: string): boolean {
  return /^[0-9a-f]{8}-[0-9a-f]{4}-[1-8][0-9a-f]{3}-[89ab][0-9a-f]{3}-[0-9a-f]{12}$/i.test(value);
}
