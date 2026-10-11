package com.yonababy.app.api

data class CredentialsBody(val email: String, val password: String)

data class RegisterBody(val email: String, val password: String, val displayName: String)

data class UpgradeBody(val method: String, val email: String, val password: String, val displayName: String)

data class FirebaseAuthBody(val idToken: String, val displayName: String? = null)

data class FirebaseUpgradeBody(val method: String, val idToken: String, val displayName: String? = null)

data class PasswordChangeBody(val currentPassword: String, val password: String)

data class EmailBody(val email: String)

data class RefreshBody(val refreshToken: String)

data class ProfileBody(val displayName: String)

data class PregnancyBody(val kind: String, val date: String)

data class BabyNameBody(val babyName: String?)

data class BirthBody(val birthDate: String, val babyName: String?)

data class FavoriteBody(val favorite: Boolean)

data class NotificationBody(val enabled: Boolean, val time: String?)

data class NotificationTypesBody(val pushEnabled: Boolean? = null, val types: Map<String, Boolean>? = null)

data class DeviceBody(val deviceId: String, val fcmToken: String, val platform: String)

data class CategoriesBody(val categories: Map<String, Boolean>)

data class CoupleInviteBody(val email: String, val message: String)

data class CoupleTokenBody(val token: String)

data class CoupleAcceptBody(val token: String, val confirm: Boolean)

data class CoupleMemoryBody(val body: String)

data class ForumTopicBody(val categoryId: String, val title: String, val body: String)

data class ForumTopicEditBody(val title: String, val body: String)

data class ForumReplyBody(val body: String, val parentReplyId: String? = null)

data class ForumTargetBody(val targetType: String, val targetId: String)

data class ForumNicknameBody(val nickname: String)

data class ForumReportBody(
    val targetType: String,
    val targetId: String,
    val reason: String,
    val note: String? = null,
)

class EmptyBody
