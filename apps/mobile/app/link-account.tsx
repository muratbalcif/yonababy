import { Redirect } from 'expo-router';
import { useAuth } from '@/features/identity/auth-context';
import { LinkAccountScreen } from '@/features/identity/link-account-screen';
import { SessionLoading } from '@/features/identity/welcome-screen';

export default function LinkAccountRoute() {
  const auth = useAuth();
  if (auth.status === 'loading') {
    return <SessionLoading />;
  }
  if (!auth.user || auth.user.status === 'guest') {
    return <Redirect href="/" />;
  }
  return <LinkAccountScreen />;
}
