package com.resepharian.app.domain.model

/**
 * Model domain profil pengguna yang sedang masuk.
 */
data class UserProfile(
    val uid: String,
    val displayName: String? = null,
    val email: String? = null,
    val createdAt: Long? = null
)
