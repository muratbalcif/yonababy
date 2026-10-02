import { Redirect } from 'expo-router';
import { useAuth } from '@/features/identity/auth-context';
import { DeletionScreen } from '@/features/identity/deletion-screen';
import { SessionLoading } from '@/features/identity/welcome-screen';

export default function DeleteAccountRoute() {
  const auth = useAuth();
  if (auth.status === 'loading') {
    return <SessionLoading />;
  }
  if (auth.status === 'anonymous' || !auth.user) {
    return <Redirect href="/" />;
  }
  return <DeletionScreen />;
}
