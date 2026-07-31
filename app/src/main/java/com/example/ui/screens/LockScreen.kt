package com.example.ui.screens

import android.widget.Toast
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.keyframes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LockType
import com.example.data.model.SecuritySettings
import com.example.security.BiometricHelper
import com.example.security.SecurityLockManager
import com.example.ui.components.PatternLockView
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.DarkBorderGlass
import com.example.ui.theme.ErrorRed
import com.example.ui.theme.FrostedGlassBackgroundGradient
import com.example.ui.theme.FrostedPrimaryGradient
import com.example.ui.theme.PrimaryBlue
import kotlinx.coroutines.delay
import kotlinx.coroutines.launch

import androidx.compose.runtime.saveable.rememberSaveable

@Composable
fun LockScreen(
    securitySettings: SecuritySettings,
    onVerifySecret: (String) -> Boolean,
    onUnlockSuccess: () -> Unit
) {
    val context = LocalContext.current
    var inputSecret by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var isLockedOut by remember { mutableStateOf(SecurityLockManager.isLockedOut()) }
    var lockoutSeconds by remember { mutableIntStateOf(SecurityLockManager.getRemainingLockoutSeconds()) }
    var hasPromptBeenShown by rememberSaveable { mutableStateOf(false) }

    val offsetX = remember { Animatable(0f) }
    val scope = rememberCoroutineScope()

    // Countdown timer for lockout
    LaunchedEffect(isLockedOut) {
        while (isLockedOut) {
            val remaining = SecurityLockManager.getRemainingLockoutSeconds()
            lockoutSeconds = remaining
            if (remaining <= 0) {
                isLockedOut = false
                errorMessage = null
                break
            }
            delay(1000)
        }
    }

    // Auto trigger biometric if enabled
    LaunchedEffect(Unit) {
        if (securitySettings.isBiometricEnabled && !isLockedOut && !hasPromptBeenShown) {
            hasPromptBeenShown = true
            val activity = (context as? androidx.fragment.app.FragmentActivity)
            if (activity != null && BiometricHelper.isBiometricAvailable(activity)) {
                BiometricHelper.showBiometricPrompt(
                    activity = activity,
                    onSuccess = { onUnlockSuccess() },
                    onError = { err -> errorMessage = err }
                )
            }
        }
    }

    fun triggerShake() {
        scope.launch {
            offsetX.animateTo(
                targetValue = 0f,
                animationSpec = keyframes {
                    durationMillis = 400
                    0f at 0
                    -20f at 50
                    20f at 100
                    -20f at 150
                    20f at 200
                    -10f at 250
                    10f at 300
                    0f at 400
                }
            )
        }
    }

    fun attemptUnlock(secret: String) {
        if (isLockedOut) return
        val success = onVerifySecret(secret)
        if (success) {
            onUnlockSuccess()
        } else {
            inputSecret = ""
            if (SecurityLockManager.isLockedOut()) {
                isLockedOut = true
                lockoutSeconds = SecurityLockManager.getRemainingLockoutSeconds()
                errorMessage = "Too many failed attempts. Try again in $lockoutSeconds seconds."
            } else {
                errorMessage = "Incorrect code. Try again."
                triggerShake()
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.SpaceBetween
        ) {
            Spacer(modifier = Modifier.height(40.dp))

            // Header Lock Icon & Title
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                modifier = Modifier.offset { IntOffset(offsetX.value.toInt(), 0) }
            ) {
                Box(
                    modifier = Modifier
                        .size(76.dp)
                        .clip(CircleShape)
                        .background(brush = FrostedPrimaryGradient),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Lock,
                        contentDescription = "Locked",
                        tint = Color.White,
                        modifier = Modifier.size(38.dp)
                    )
                }

                Spacer(modifier = Modifier.height(18.dp))

                Text(
                    text = "Vault",
                    style = MaterialTheme.typography.headlineMedium.copy(fontWeight = FontWeight.Bold),
                    color = Color.White
                )

                Spacer(modifier = Modifier.height(4.dp))

                Text(
                    text = if (isLockedOut) "Vault Temporarily Locked" else "Enter security code to unlock",
                    style = MaterialTheme.typography.bodyMedium,
                    color = Color.White.copy(alpha = 0.6f)
                )

                if (errorMessage != null) {
                    Spacer(modifier = Modifier.height(12.dp))
                    Text(
                        text = errorMessage!!,
                        style = MaterialTheme.typography.bodyMedium.copy(color = ErrorRed, fontWeight = FontWeight.Bold),
                        textAlign = TextAlign.Center
                    )
                }
            }

            // Lock input mechanism
            if (isLockedOut) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = "$lockoutSeconds s",
                        style = MaterialTheme.typography.displayMedium.copy(
                            fontWeight = FontWeight.ExtraBold,
                            color = ErrorRed
                        )
                    )
                    Text(
                        text = "Please wait before trying again",
                        color = Color.White.copy(alpha = 0.6f)
                    )
                }
            } else {
                when (securitySettings.lockType) {
                    LockType.PIN -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            // PIN Dots
                            Row(
                                horizontalArrangement = Arrangement.spacedBy(16.dp),
                                modifier = Modifier
                                    .padding(vertical = 20.dp)
                                    .offset { IntOffset(offsetX.value.toInt(), 0) }
                            ) {
                                repeat(4) { index ->
                                    val isFilled = index < inputSecret.length
                                    Box(
                                        modifier = Modifier
                                            .size(16.dp)
                                            .clip(CircleShape)
                                            .background(
                                                if (isFilled) PrimaryBlue else Color.White.copy(alpha = 0.2f)
                                            )
                                    )
                                }
                            }

                            // Keypad 1-9, 0, Backspace, Biometric
                            val keyMatrix = listOf(
                                listOf("1", "2", "3"),
                                listOf("4", "5", "6"),
                                listOf("7", "8", "9"),
                                listOf("BIO", "0", "DEL")
                            )

                            Column(verticalArrangement = Arrangement.spacedBy(16.dp)) {
                                keyMatrix.forEach { row ->
                                    Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                                        row.forEach { key ->
                                            KeypadButton(
                                                key = key,
                                                isBiometricAvailable = securitySettings.isBiometricEnabled,
                                                onKeyClick = {
                                                    when (key) {
                                                        "DEL" -> {
                                                            if (inputSecret.isNotEmpty()) {
                                                                inputSecret = inputSecret.dropLast(1)
                                                            }
                                                        }
                                                        "BIO" -> {
                                                            val activity = (context as? androidx.fragment.app.FragmentActivity)
                                                            if (activity != null) {
                                                                BiometricHelper.showBiometricPrompt(
                                                                    activity = activity,
                                                                    onSuccess = { onUnlockSuccess() },
                                                                    onError = { err -> errorMessage = err }
                                                                )
                                                            }
                                                        }
                                                        else -> {
                                                            if (inputSecret.length < 4) {
                                                                inputSecret += key
                                                                if (inputSecret.length == 4) {
                                                                    attemptUnlock(inputSecret)
                                                                }
                                                            }
                                                        }
                                                    }
                                                }
                                            )
                                        }
                                    }
                                }
                            }
                        }
                    }
                    LockType.PASSWORD -> {
                        Column(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            OutlinedTextField(
                                value = inputSecret,
                                onValueChange = { inputSecret = it },
                                label = { Text("Password") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            Button(
                                onClick = { attemptUnlock(inputSecret) },
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .height(50.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                            ) {
                                Text("Unlock", fontWeight = FontWeight.Bold)
                            }
                        }
                    }
                    LockType.PATTERN -> {
                        PatternLockView(
                            modifier = Modifier.size(280.dp),
                            isError = errorMessage != null,
                            onPatternComplete = { patternStr ->
                                attemptUnlock(patternStr)
                            }
                        )
                    }
                    else -> {
                        // Fallback
                        Button(onClick = { onUnlockSuccess() }) {
                            Text("Unlock Vault")
                        }
                    }
                }
            }

            // Biometric quick button if biometrics enabled and not in keypad
            if (securitySettings.isBiometricEnabled && securitySettings.lockType != LockType.PIN && !isLockedOut) {
                IconButton(
                    onClick = {
                        val activity = (context as? androidx.fragment.app.FragmentActivity)
                        if (activity != null) {
                            BiometricHelper.showBiometricPrompt(
                                activity = activity,
                                onSuccess = { onUnlockSuccess() },
                                onError = { err -> errorMessage = err }
                            )
                        }
                    }
                ) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = "Fingerprint",
                        tint = PrimaryBlue,
                        modifier = Modifier.size(36.dp)
                    )
                }
            } else {
                Spacer(modifier = Modifier.height(20.dp))
            }
        }
    }
}

@Composable
private fun KeypadButton(
    key: String,
    isBiometricAvailable: Boolean,
    onKeyClick: () -> Unit
) {
    val isActionKey = key == "DEL" || key == "BIO"
    val modifier = if (isActionKey) {
        Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(Color.Transparent)
            .clickable { onKeyClick() }
    } else {
        Modifier
            .size(72.dp)
            .clip(CircleShape)
            .background(Color(0x1AFFFFFF))
            .border(1.dp, DarkBorderGlass, CircleShape)
            .clickable { onKeyClick() }
    }

    Box(
        modifier = modifier,
        contentAlignment = Alignment.Center
    ) {
        when (key) {
            "DEL" -> {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                    contentDescription = "Delete",
                    tint = Color.White.copy(alpha = 0.8f),
                    modifier = Modifier.size(24.dp)
                )
            }
            "BIO" -> {
                if (isBiometricAvailable) {
                    Icon(
                        imageVector = Icons.Default.Fingerprint,
                        contentDescription = "Fingerprint",
                        tint = PrimaryBlue,
                        modifier = Modifier.size(28.dp)
                    )
                }
            }
            else -> {
                Text(
                    text = key,
                    style = MaterialTheme.typography.titleLarge.copy(
                        fontWeight = FontWeight.Bold,
                        color = Color.White,
                        fontSize = 26.sp
                    )
                )
            }
        }
    }
}
