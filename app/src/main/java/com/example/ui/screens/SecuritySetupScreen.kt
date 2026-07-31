package com.example.ui.screens

import android.widget.Toast
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Fingerprint
import androidx.compose.material.icons.filled.GridOn
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Pin
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.LockType
import com.example.security.BiometricHelper
import com.example.ui.components.PatternLockView
import com.example.ui.theme.DarkBackground
import com.example.ui.theme.PrimaryBlue

@Composable
fun SecuritySetupScreen(
    onSetupComplete: (LockType, String, Boolean) -> Unit
) {
    val context = LocalContext.current
    var selectedLockType by remember { mutableStateOf(LockType.PIN) }
    var inputSecret by remember { mutableStateOf("") }
    var confirmSecret by remember { mutableStateOf("") }
    var isConfirming by remember { mutableStateOf(false) }
    var enableBiometrics by remember { mutableStateOf(false) }
    val isBiometricSupported = remember { BiometricHelper.isBiometricAvailable(context) }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(DarkBackground)
            .padding(24.dp)
    ) {
        Column(
            modifier = Modifier.fillMaxSize(),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Spacer(modifier = Modifier.height(32.dp))

            Icon(
                imageVector = Icons.Default.Lock,
                contentDescription = null,
                tint = PrimaryBlue,
                modifier = Modifier.size(56.dp)
            )

            Spacer(modifier = Modifier.height(16.dp))

            Text(
                text = if (!isConfirming) "Create Security Lock" else "Confirm Security Lock",
                style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.Bold),
                color = Color.White
            )

            Text(
                text = if (!isConfirming) "Choose your preferred lock type to protect your vault" else "Re-enter to confirm your lock credential",
                style = MaterialTheme.typography.bodyMedium,
                color = Color.White.copy(alpha = 0.6f),
                textAlign = TextAlign.Center
            )

            Spacer(modifier = Modifier.height(24.dp))

            if (!isConfirming) {
                // Lock type selector tabs
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clip(RoundedCornerShape(16.dp))
                        .background(MaterialTheme.colorScheme.surfaceVariant)
                        .padding(4.dp),
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    LockTypeTab(
                        title = "PIN",
                        icon = Icons.Default.Pin,
                        isSelected = selectedLockType == LockType.PIN,
                        onClick = { selectedLockType = LockType.PIN; inputSecret = "" }
                    )
                    LockTypeTab(
                        title = "Password",
                        icon = Icons.Default.Lock,
                        isSelected = selectedLockType == LockType.PASSWORD,
                        onClick = { selectedLockType = LockType.PASSWORD; inputSecret = "" }
                    )
                    LockTypeTab(
                        title = "Pattern",
                        icon = Icons.Default.GridOn,
                        isSelected = selectedLockType == LockType.PATTERN,
                        onClick = { selectedLockType = LockType.PATTERN; inputSecret = "" }
                    )
                }

                Spacer(modifier = Modifier.height(24.dp))
            }

            // Lock Input view
            Box(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth(),
                contentAlignment = Alignment.Center
            ) {
                when (selectedLockType) {
                    LockType.PIN, LockType.PASSWORD -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            OutlinedTextField(
                                value = if (!isConfirming) inputSecret else confirmSecret,
                                onValueChange = {
                                    if (!isConfirming) inputSecret = it else confirmSecret = it
                                },
                                label = { Text(if (!isConfirming) "Enter ${selectedLockType.name}" else "Confirm ${selectedLockType.name}") },
                                visualTransformation = PasswordVisualTransformation(),
                                singleLine = true,
                                modifier = Modifier.fillMaxWidth(),
                                shape = RoundedCornerShape(16.dp)
                            )

                            if (isBiometricSupported) {
                                Spacer(modifier = Modifier.height(24.dp))
                                Row(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .clip(RoundedCornerShape(16.dp))
                                        .background(MaterialTheme.colorScheme.surfaceVariant)
                                        .padding(16.dp),
                                    verticalAlignment = Alignment.CenterVertically,
                                    horizontalArrangement = Arrangement.SpaceBetween
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(
                                            imageVector = Icons.Default.Fingerprint,
                                            contentDescription = null,
                                            tint = PrimaryBlue
                                        )
                                        Spacer(modifier = Modifier.width(12.dp))
                                        Column {
                                            Text("Fingerprint / Face Unlock", fontWeight = FontWeight.Bold, color = Color.White)
                                            Text("Quick unlock using biometrics", style = MaterialTheme.typography.bodySmall, color = Color.White.copy(alpha = 0.6f))
                                        }
                                    }
                                    Switch(
                                        checked = enableBiometrics,
                                        onCheckedChange = { enableBiometrics = it },
                                        colors = SwitchDefaults.colors(checkedThumbColor = PrimaryBlue)
                                    )
                                }
                            }
                        }
                    }
                    LockType.PATTERN -> {
                        Column(horizontalAlignment = Alignment.CenterHorizontally) {
                            Text(
                                text = if (!isConfirming) "Draw Pattern" else "Draw Pattern Again",
                                style = MaterialTheme.typography.titleMedium,
                                color = PrimaryBlue
                            )
                            Spacer(modifier = Modifier.height(16.dp))
                            PatternLockView(
                                modifier = Modifier.size(280.dp),
                                onPatternComplete = { patternStr ->
                                    if (!isConfirming) {
                                        inputSecret = patternStr
                                        isConfirming = true
                                    } else {
                                        confirmSecret = patternStr
                                        if (inputSecret == confirmSecret) {
                                            onSetupComplete(LockType.PATTERN, inputSecret, enableBiometrics)
                                        } else {
                                            Toast.makeText(context, "Patterns do not match. Try again.", Toast.LENGTH_SHORT).show()
                                            isConfirming = false
                                            inputSecret = ""
                                            confirmSecret = ""
                                        }
                                    }
                                }
                            )
                        }
                    }
                    else -> {}
                }
            }

            // Action Button for PIN/Password
            if (selectedLockType == LockType.PIN || selectedLockType == LockType.PASSWORD) {
                Button(
                    onClick = {
                        if (!isConfirming) {
                            if (inputSecret.length < 4) {
                                Toast.makeText(context, "Minimum 4 characters required", Toast.LENGTH_SHORT).show()
                                return@Button
                            }
                            isConfirming = true
                        } else {
                            if (inputSecret == confirmSecret) {
                                onSetupComplete(selectedLockType, inputSecret, enableBiometrics)
                            } else {
                                Toast.makeText(context, "Credentials do not match. Try again.", Toast.LENGTH_SHORT).show()
                                isConfirming = false
                                inputSecret = ""
                                confirmSecret = ""
                            }
                        }
                    },
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(52.dp),
                    shape = RoundedCornerShape(16.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = PrimaryBlue)
                ) {
                    Text(
                        text = if (!isConfirming) "Continue" else "Save & Finish",
                        fontWeight = FontWeight.Bold,
                        fontSize = 16.sp
                    )
                }
            }
        }
    }
}

@Composable
private fun LockTypeTab(
    title: String,
    icon: ImageVector,
    isSelected: Boolean,
    onClick: () -> Unit
) {
    Box(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .background(if (isSelected) PrimaryBlue else Color.Transparent)
            .clickable { onClick() }
            .padding(horizontal = 16.dp, vertical = 10.dp),
        contentAlignment = Alignment.Center
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(
                imageVector = icon,
                contentDescription = title,
                tint = if (isSelected) Color.White else Color.White.copy(alpha = 0.6f),
                modifier = Modifier.size(16.dp)
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
                text = title,
                color = if (isSelected) Color.White else Color.White.copy(alpha = 0.6f),
                fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Normal,
                fontSize = 13.sp
            )
        }
    }
}
