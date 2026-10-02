import { HomeScreen } from '@/features/home/home-screen';
import { useAuth } from '@/features/identity/auth-context';
import { sessionDestination } from '@/features/identity/identity-rules';
import {
  SessionLoading,
  WelcomeScreen,
} from '@/features/identity/welcome-screen';

export default function IndexRoute() {
  const auth = useAuth();

  const destination = sessionDestination(auth.status);
  if (destination === 'loading') {
    return <SessionLoading />;
  }
  if (destination === 'welcome' || !auth.user) {
    return <WelcomeScreen />;
  }
  return (
    <HomeScreen
      onLogout={() => {
        void auth.signOut();
      }}
      user={auth.user}
    />
  );
}
