import type { AccountDeletionRequest, UserProfile } from '@yonababy/shared';

export type UserRecord = {
  id: string;
  email: string | null;
  displayName: string | null;
  avatarUrl: string | null;
  status: string;
  createdAt: Date;
  updatedAt: Date;
};

export type IdentityRecord = {
  id: string;
  userId: string;
  provider: string;
  providerSubject: string;
  passwordHash: string | null;
  emailVerified: boolean;
};

export type SessionRecord = {
  id: string;
  userId: string;
  tokenHash: string;
  expiresAt: Date;
  revokedAt: Date | null;
  replacedById: string | null;
};

export type PasswordResetRecord = {
  id: string;
  userId: string;
  tokenHash: string;
  expiresAt: Date;
  usedAt: Date | null;
};

export type DeletionRequestRecord = {
  id: string;
  userId: string;
  status: string;
  requestedAt: Date;
  completedAt: Date | null;
  processedAt: Date | null;
  processedBy: string | null;
  internalNote: string | null;
};

export type PublicUser = UserProfile;

export type TokenPair = {
  accessToken: string;
  refreshToken: string;
  expiresIn: number;
};

export type AuthResponse = {
  user: PublicUser;
  tokens: TokenPair;
};

export type DeletionRequestResponse = AccountDeletionRequest;

export type ProfileView = PublicUser & {
  emailVerified: boolean | null;
  hasPassword: boolean;
  hasGoogle: boolean;
};

export type MeResponse = ProfileView & {
  deletionRequest: DeletionRequestResponse | null;
};

export function toPublicUser(user: UserRecord): PublicUser {
  return {
    id: user.id,
    email: user.email,
    displayName: user.displayName,
    avatarUrl: user.avatarUrl,
    status: user.status,
  };
}

export function toDeletionResponse(
  request: DeletionRequestRecord,
): DeletionRequestResponse {
  return {
    id: request.id,
    status: request.status as DeletionRequestResponse['status'],
    requestedAt: request.requestedAt.toISOString(),
  };
}
