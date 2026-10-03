import { HomeScreen } from '@/features/home/home-screen';
import { useAuth } from '@/features/identity/auth-context';
import { sessionDestination } from '@/features/identity/identity-rules';
import { SetupScreen } from '@/features/identity/setup-screen';
import {
  SessionLoading,
  WelcomeScreen,
} from '@/features/identity/welcome-screen';

export default function IndexRoute() {
  const auth = useAuth();
  const destination = sessionDestination(auth.status, {
    role: auth.user?.status ?? 'active',
    onboarded: auth.onboarded,
  });

  if (destination === 'loading') {
    return <SessionLoading />;
  }
  if (destination === 'welcome' || !auth.user) {
    return <WelcomeScreen />;
  }
  if (destination === 'onboarding') {
    return <SetupScreen embedded />;
  }
  return (
    <HomeScreen
      onClosePregnancy={() => auth.closePregnancy()}
      preferences={auth.preferences}
      pregnancy={auth.pregnancy}
      user={auth.user}
    />
  );
}
