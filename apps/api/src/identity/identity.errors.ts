import { ApiError } from '../common/api-error.js';

export const identityErrors = {
  invalidCredentials: () =>
    new ApiError(401, 'invalid_credentials', 'E-posta veya parola hatalı.'),
  invalidEmail: () =>
    new ApiError(400, 'validation_error', 'E-posta adresi geçersiz.'),
  invalidProfile: () =>
    new ApiError(400, 'validation_error', 'Profil bilgisi geçersiz.'),
  emailUnavailable: () =>
    new ApiError(
      409,
      'email_unavailable',
      'Kayıt tamamlanamadı. Bilgileri kontrol edip yeniden deneyin.',
    ),
  passwordUnavailable: () =>
    new ApiError(409, 'password_unavailable', 'Bu hesapta parola yok.'),
  currentPasswordRejected: () =>
    new ApiError(401, 'invalid_credentials', 'Mevcut parola hatalı.'),
  passwordTooWeak: () =>
    new ApiError(
      400,
      'password_too_weak',
      'Parola en az 12 karakter olmalı ve harf ile rakam içermelidir.',
    ),
  invalidGoogleToken: () =>
    new ApiError(401, 'invalid_google_token', 'Google kimliği doğrulanamadı.'),
  invalidFirebaseToken: () =>
    new ApiError(401, 'invalid_firebase_token', 'Kimlik doğrulanamadı.'),
  registrationRequired: () =>
    new ApiError(409, 'registration_required', 'Hesabını tamamlamak için adını yaz.'),
  googleEmailUnverified: () =>
    new ApiError(
      401,
      'google_email_unverified',
      'Google e-posta adresi doğrulanmamış.',
    ),
  googleAccountNotLinked: () =>
    new ApiError(
      409,
      'google_account_not_linked',
      'Bu e-posta mevcut bir hesapla otomatik birleştirilmedi.',
    ),
  upgradeRejected: () =>
    new ApiError(
      409,
      'upgrade_rejected',
      'Misafir verisi başka bir hesaba taşınmadı.',
    ),
  invalidRefreshToken: () =>
    new ApiError(401, 'invalid_refresh_token', 'Oturum yenilenemedi.'),
  invalidAccessToken: () =>
    new ApiError(401, 'invalid_access_token', 'Oturum doğrulanamadı.'),
  emailNotConfigured: () =>
    new ApiError(
      503,
      'email_not_configured',
      'Parola sıfırlama e-postası yapılandırılmadı.',
    ),
  invalidResetToken: () =>
    new ApiError(
      401,
      'invalid_reset_token',
      'Sıfırlama bağlantısı geçersiz.',
    ),
  identityNotConfigured: () =>
    new ApiError(
      503,
      'identity_not_configured',
      'Google girişi yapılandırılmadı.',
    ),
  linkRejected: () =>
    new ApiError(409, 'link_rejected', 'Hesaplar birleştirilmedi.'),
  deletionNotFound: () =>
    new ApiError(404, 'deletion_not_found', 'Açık silme talebi yok.'),
  deletionLocked: () =>
    new ApiError(409, 'deletion_locked', 'Bu talep artık iptal edilemez.'),
  rateLimited: () =>
    new ApiError(
      429,
      'rate_limited',
      'Çok fazla deneme yapıldı. Bir süre sonra yeniden deneyin.',
    ),
};
