package com.example.data.model

enum class LockType {
    NONE,
    PIN,
    PASSWORD,
    PATTERN,
    BIOMETRIC
}

enum class AutoLockTimeout(val label: String, val seconds: Long) {
    IMMEDIATELY("Immediately", 0L),
    SEC_30("30 seconds", 30L),
    MIN_1("1 minute", 60L),
    MIN_5("5 minutes", 300L),
    MIN_10("10 minutes", 600L)
}

enum class ThemeMode(val label: String) {
    SYSTEM("System Default"),
    LIGHT("Light Mode"),
    DARK("Dark Mode")
}

enum class SortOption(val label: String) {
    NEWEST("Newest First"),
    OLDEST("Oldest First"),
    NAME("Name A-Z"),
    SIZE("Size (Largest)")
}

data class SecuritySettings(
    val lockType: LockType = LockType.NONE,
    val secretHash: String = "",
    val salt: String = "",
    val isBiometricEnabled: Boolean = false,
    val isPatternEnabled: Boolean = false,
    val autoLockTimeout: AutoLockTimeout = AutoLockTimeout.IMMEDIATELY,
    val themeMode: ThemeMode = ThemeMode.DARK,
    val isOnboardingCompleted: Boolean = false,
    val recycleBinAutoCleanDays: Int = 30
)
