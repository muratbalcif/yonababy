'use client';

import { useEffect, useState } from 'react';
import { ErrorState } from '@/components/error-state';
import { LoadingState } from '@/components/loading-state';
import { fetchHealth } from '@/services/api-client';

type PanelStatus = 'loading' | 'ready' | 'error';

export function OverviewPanel() {
  const [status, setStatus] = useState<PanelStatus>('loading');
  const [message, setMessage] = useState('');
  const [attempt, setAttempt] = useState(0);

  useEffect(() => {
    let cancelled = false;

    fetchHealth()
      .then((health) => {
        if (cancelled) {
          return;
        }
        setMessage(`${health.service}: ${health.status}`);
        setStatus('ready');
      })
      .catch((error: unknown) => {
        if (cancelled) {
          return;
        }
        setMessage(error instanceof Error ? error.message : 'İstek başarısız.');
        setStatus('error');
      });

    return () => {
      cancelled = true;
    };
  }, [attempt]);

  return (
    <section>
      <h1>Genel bakış</h1>
      <p className="lede">API bağlantısının durumudur. İçerik, forum ve yetki ekranları soldaki menüdedir.</p>
      <div className="panel">
      {status === 'loading' ? <LoadingState /> : null}
      {status === 'error' ? (
        <ErrorState
          message={message}
          onRetry={() => {
            setStatus('loading');
            setAttempt((value) => value + 1);
          }}
        />
      ) : null}
      {status === 'ready' ? <p className="status">{message}</p> : null}
      </div>
    </section>
  );
}
