package com.example.security

import java.security.MessageDigest
import java.security.SecureRandom
import kotlin.experimental.and

object SecurityLockManager {
    private const val MAX_FAILED_ATTEMPTS = 5
    private const val LOCKOUT_DURATION_MS = 30000L // 30 seconds lockout

    private var failedAttempts = 0
    private var lockoutEndTime = 0L

    fun generateSalt(): String {
        val random = SecureRandom()
        val salt = ByteArray(16)
        random.nextBytes(salt)
        return salt.joinToString("") { "%02x".format(it) }
    }

    fun hashSecret(secret: String, salt: String): String {
        val digest = MessageDigest.getInstance("SHA-256")
        digest.update(salt.toByteArray())
        val hash = digest.digest(secret.toByteArray())
        return hash.joinToString("") { "%02x".format(it) }
    }

    fun isLockedOut(): Boolean {
        if (lockoutEndTime == 0L) return false
        val currentTime = System.currentTimeMillis()
        if (currentTime < lockoutEndTime) {
            return true
        } else {
            // Lockout period expired
            lockoutEndTime = 0L
            failedAttempts = 0
            return false
        }
    }

    fun getRemainingLockoutSeconds(): Int {
        if (!isLockedOut()) return 0
        val remainingMs = lockoutEndTime - System.currentTimeMillis()
        return (remainingMs / 1000).toInt().coerceAtLeast(1)
    }

    fun recordFailedAttempt(): Boolean {
        failedAttempts++
        if (failedAttempts >= MAX_FAILED_ATTEMPTS) {
            lockoutEndTime = System.currentTimeMillis() + LOCKOUT_DURATION_MS
            return true // Triggered lockout
        }
        return false
    }

    fun resetFailedAttempts() {
        failedAttempts = 0
        lockoutEndTime = 0L
    }

    fun getFailedAttempts(): Int = failedAttempts
}
