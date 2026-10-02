export const APP_NAME = 'yonababy';

export type HealthResponse = {
  status: 'ok';
  service: 'yonababy-api';
  database: 'not_checked';
};

export type ApiErrorBody = {
  code: string;
  message: string;
  requestId: string;
};

export type {
  AccountDeletionRequest,
  AccountDeletionStatus,
  AuthResponse,
  AuthTokens,
  GoogleAuthRequest,
  GoogleLinkDecision,
  GuestAuthResponse,
  LoginRequest,
  RefreshTokenRequest,
  RegisterRequest,
  UpdateProfileRequest,
  UserProfile,
} from './identity.js';

export { googleEmailLinkDecision } from './identity.js';
