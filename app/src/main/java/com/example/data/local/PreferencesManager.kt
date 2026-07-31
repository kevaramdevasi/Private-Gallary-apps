package com.example.data.local

import android.content.Context
import android.content.SharedPreferences
import com.example.data.model.AutoLockTimeout
import com.example.data.model.LockType
import com.example.data.model.SecuritySettings
import com.example.data.model.ThemeMode
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

class PreferencesManager(context: Context) {
    private val prefs: SharedPreferences = context.getSharedPreferences("mx_vault_prefs", Context.MODE_PRIVATE)

    private val _securitySettings = MutableStateFlow(loadSettings())
    val securitySettings: StateFlow<SecuritySettings> = _securitySettings.asStateFlow()

    private fun loadSettings(): SecuritySettings {
        val lockTypeName = prefs.getString("lock_type", LockType.NONE.name) ?: LockType.NONE.name
        val lockType = try { LockType.valueOf(lockTypeName) } catch (e: Exception) { LockType.NONE }
        
        val secretHash = prefs.getString("secret_hash", "") ?: ""
        val salt = prefs.getString("salt", "") ?: ""
        val isBiometricEnabled = prefs.getBoolean("biometric_enabled", false)
        val isPatternEnabled = prefs.getBoolean("pattern_enabled", false)
        
        val timeoutName = prefs.getString("autolock_timeout", AutoLockTimeout.IMMEDIATELY.name) ?: AutoLockTimeout.IMMEDIATELY.name
        val autoLockTimeout = try { AutoLockTimeout.valueOf(timeoutName) } catch (e: Exception) { AutoLockTimeout.IMMEDIATELY }
        
        val themeName = prefs.getString("theme_mode", ThemeMode.DARK.name) ?: ThemeMode.DARK.name
        val themeMode = try { ThemeMode.valueOf(themeName) } catch (e: Exception) { ThemeMode.DARK }
        
        val isOnboardingCompleted = prefs.getBoolean("onboarding_completed", false)
        val recycleBinAutoCleanDays = prefs.getInt("recycle_bin_clean_days", 30)

        return SecuritySettings(
            lockType = lockType,
            secretHash = secretHash,
            salt = salt,
            isBiometricEnabled = isBiometricEnabled,
            isPatternEnabled = isPatternEnabled,
            autoLockTimeout = autoLockTimeout,
            themeMode = themeMode,
            isOnboardingCompleted = isOnboardingCompleted,
            recycleBinAutoCleanDays = recycleBinAutoCleanDays
        )
    }

    fun setOnboardingCompleted(completed: Boolean) {
        prefs.edit().putBoolean("onboarding_completed", completed).apply()
        _securitySettings.value = _securitySettings.value.copy(isOnboardingCompleted = completed)
    }

    fun saveSecurityLock(lockType: LockType, secretHash: String, salt: String, biometricEnabled: Boolean = false) {
        prefs.edit()
            .putString("lock_type", lockType.name)
            .putString("secret_hash", secretHash)
            .putString("salt", salt)
            .putBoolean("biometric_enabled", biometricEnabled)
            .apply()

        _securitySettings.value = _securitySettings.value.copy(
            lockType = lockType,
            secretHash = secretHash,
            salt = salt,
            isBiometricEnabled = biometricEnabled
        )
    }

    fun setBiometricEnabled(enabled: Boolean) {
        prefs.edit().putBoolean("biometric_enabled", enabled).apply()
        _securitySettings.value = _securitySettings.value.copy(isBiometricEnabled = enabled)
    }

    fun setAutoLockTimeout(timeout: AutoLockTimeout) {
        prefs.edit().putString("autolock_timeout", timeout.name).apply()
        _securitySettings.value = _securitySettings.value.copy(autoLockTimeout = timeout)
    }

    fun setThemeMode(mode: ThemeMode) {
        prefs.edit().putString("theme_mode", mode.name).apply()
        _securitySettings.value = _securitySettings.value.copy(themeMode = mode)
    }
}
