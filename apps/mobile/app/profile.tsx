import { Redirect } from 'expo-router';
import { useAuth } from '@/features/identity/auth-context';
import { ProfileScreen } from '@/features/identity/profile-screen';
import { SessionLoading } from '@/features/identity/welcome-screen';

export default function ProfileRoute() {
  const auth = useAuth();
  if (auth.status === 'loading') {
    return <SessionLoading />;
  }
  if (!auth.user) {
    return <Redirect href="/" />;
  }
  return <ProfileScreen />;
}
