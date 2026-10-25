export type UserProfile = {
  id: string;
  email: string | null;
  displayName: string | null;
  avatarUrl: string | null;
  status: string;
};

export type AuthTokens = {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
};

export type RegisterRequest = {
  email: string;
  password: string;
};

export type LoginRequest = RegisterRequest;

export type GoogleAuthRequest = {
  idToken: string;
};

export type RefreshTokenRequest = {
  refreshToken: string;
};

export type AuthResponse = {
  user: UserProfile;
  tokens: AuthTokens;
};

export type GuestAuthResponse = AuthResponse;

export type UpdateProfileRequest = {
  displayName?: string | null;
  avatarUrl?: string | null;
};

export type AccountDeletionStatus =
  | 'pending'
  | 'in_progress'
  | 'completed'
  | 'rejected'
  | 'cancelled';

export type AccountDeletionRequest = {
  id: string;
  status: AccountDeletionStatus;
  requestedAt: string;
};

export type GoogleLinkDecision = 'ok' | 'unverified' | 'mismatch';

export type FirebaseAccountAction = 'resume' | 'create' | 'upgrade' | 'conflict' | 'reject' | 'registration';

export function firebaseAccountAction(input: {
  linkedUserId: string | null;
  emailOwnerId: string | null;
  sessionUserId: string | null;
  sessionIsGuest: boolean;
  displayNameReady: boolean;
}): FirebaseAccountAction {
  if (input.sessionIsGuest) {
    if (input.linkedUserId && input.linkedUserId !== input.sessionUserId) {
      return 'reject';
    }
    if (input.linkedUserId) {
      return 'resume';
    }
    if (input.emailOwnerId && input.emailOwnerId !== input.sessionUserId) {
      return 'reject';
    }
    return input.displayNameReady ? 'upgrade' : 'registration';
  }
  if (input.linkedUserId) {
    return 'resume';
  }
  if (input.emailOwnerId) {
    return 'conflict';
  }
  return input.displayNameReady ? 'create' : 'registration';
}

export function googleEmailLinkDecision(
  accountEmail: string | null,
  googleEmail: string,
  emailVerified: boolean,
): GoogleLinkDecision {
  const email = googleEmail.trim().toLowerCase();
  if (!emailVerified || email.length === 0) {
    return 'unverified';
  }
  if (!accountEmail || accountEmail !== email) {
    return 'mismatch';
  }
  return 'ok';
}
