package com.example.ui.screens.security

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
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
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material3.Button
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp

@Composable
fun CreatePinScreen(
    businessName: String,
    isBusy: Boolean,
    errorMessage: String?,
    onPinConfirmed: (String) -> Unit,
    onSkipPin: () -> Unit
) {
    var firstPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var stepConfirm by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }

    val activeValue = if (stepConfirm) confirmPin else firstPin

    PinKeypadScaffold(
        title = if (stepConfirm) "Confirm Security PIN" else "Create Security PIN",
        subtitle = if (stepConfirm) {
            "Re-enter your 4-digit PIN to lock $businessName"
        } else {
            "Protect your store ledger offline with a 4-digit PIN (never stored as plain text)."
        },
        pinLength = activeValue.length,
        maxLength = 4,
        errorMessage = localError ?: errorMessage,
        onDigitClick = { digit ->
            localError = null
            if (!stepConfirm) {
                if (firstPin.length < 4) {
                    firstPin += digit
                    if (firstPin.length == 4) {
                        stepConfirm = true
                    }
                }
            } else {
                if (confirmPin.length < 4) {
                    confirmPin += digit
                    if (confirmPin.length == 4) {
                        if (confirmPin == firstPin) {
                            onPinConfirmed(confirmPin)
                        } else {
                            localError = "PINs did not match. Please try again."
                            confirmPin = ""
                        }
                    }
                }
            }
        },
        onBackspaceClick = {
            localError = null
            if (stepConfirm) {
                if (confirmPin.isNotEmpty()) {
                    confirmPin = confirmPin.dropLast(1)
                } else {
                    stepConfirm = false
                    firstPin = firstPin.dropLast(1)
                }
            } else if (firstPin.isNotEmpty()) {
                firstPin = firstPin.dropLast(1)
            }
        },
        bottomContent = {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                if (stepConfirm) {
                    TextButton(onClick = {
                        firstPin = ""
                        confirmPin = ""
                        stepConfirm = false
                        localError = null
                    }) {
                        Text("Start Over")
                    }
                } else {
                    Spacer(modifier = Modifier.size(1.dp))
                }
                TextButton(
                    onClick = onSkipPin,
                    enabled = !isBusy,
                    modifier = Modifier.testTag("skip_pin_button")
                ) {
                    Text("Set up later")
                }
            }
        }
    )
}

@Composable
fun VerifyPinScreen(
    businessName: String,
    isBusy: Boolean,
    errorMessage: String?,
    onSubmitPin: (String) -> Unit
) {
    var enteredPin by remember { mutableStateOf("") }

    PinKeypadScaffold(
        title = businessName.ifBlank { "BizTrack NG" },
        subtitle = "Enter your 4 to 6 digit security PIN to unlock your store.",
        pinLength = enteredPin.length,
        maxLength = 6,
        errorMessage = errorMessage,
        onDigitClick = { digit ->
            if (enteredPin.length < 6) {
                enteredPin += digit
                if (enteredPin.length == 4) {
                    // Auto-submit on 4 digits for snappy UX; if user has 5-6 digit PIN, Unlock button also works
                    onSubmitPin(enteredPin)
                }
            }
        },
        onBackspaceClick = {
            if (enteredPin.isNotEmpty()) {
                enteredPin = enteredPin.dropLast(1)
            }
        },
        bottomContent = {
            Button(
                onClick = {
                    if (enteredPin.length >= 4) onSubmitPin(enteredPin)
                },
                enabled = enteredPin.length >= 4 && !isBusy,
                modifier = Modifier
                    .fillMaxWidth()
                    .height(50.dp)
                    .testTag("verify_pin_unlock_button")
            ) {
                Text(if (isBusy) "Verifying..." else "Unlock Store")
            }
        }
    )
}

@Composable
private fun PinKeypadScaffold(
    title: String,
    subtitle: String,
    pinLength: Int,
    maxLength: Int,
    errorMessage: String?,
    onDigitClick: (String) -> Unit,
    onBackspaceClick: () -> Unit,
    bottomContent: @Composable () -> Unit
) {
    Scaffold(containerColor = MaterialTheme.colorScheme.background) { innerPadding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(innerPadding)
                .padding(horizontal = 24.dp, vertical = 20.dp),
            contentAlignment = Alignment.Center
        ) {
            Column(
                modifier = Modifier.widthIn(max = 380.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(18.dp)
            ) {
                Box(
                    modifier = Modifier
                        .size(64.dp)
                        .clip(CircleShape)
                        .background(MaterialTheme.colorScheme.primary),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = Icons.Filled.Lock,
                        contentDescription = "Security lock",
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(30.dp)
                    )
                }

                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Text(
                        text = title,
                        style = MaterialTheme.typography.headlineSmall,
                        fontWeight = FontWeight.Bold,
                        textAlign = TextAlign.Center
                    )
                    Spacer(modifier = Modifier.height(6.dp))
                    Text(
                        text = subtitle,
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center
                    )
                }

                // PIN Dots
                Row(
                    horizontalArrangement = Arrangement.spacedBy(14.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    repeat(maxLength) { idx ->
                        val filled = idx < pinLength
                        Box(
                            modifier = Modifier
                                .size(16.dp)
                                .clip(CircleShape)
                                .background(
                                    if (filled) MaterialTheme.colorScheme.primary
                                    else MaterialTheme.colorScheme.outline.copy(alpha = 0.4f)
                                )
                        )
                    }
                }

                if (!errorMessage.isNullOrBlank()) {
                    Text(
                        text = errorMessage,
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.error,
                        textAlign = TextAlign.Center
                    )
                }

                // Number Pad
                val rows = listOf(
                    listOf("1", "2", "3"),
                    listOf("4", "5", "6"),
                    listOf("7", "8", "9"),
                    listOf("", "0", "DEL")
                )

                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    rows.forEach { row ->
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(16.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            row.forEach { key ->
                                when (key) {
                                    "" -> Spacer(modifier = Modifier.size(72.dp))
                                    "DEL" -> {
                                        Surface(
                                            onClick = onBackspaceClick,
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                            modifier = Modifier
                                                .size(72.dp)
                                                .testTag("pin_backspace")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Icon(
                                                    imageVector = Icons.AutoMirrored.Filled.Backspace,
                                                    contentDescription = "Backspace",
                                                    tint = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                    else -> {
                                        Surface(
                                            onClick = { onDigitClick(key) },
                                            shape = CircleShape,
                                            color = MaterialTheme.colorScheme.surface,
                                            border = BorderStroke(1.dp, MaterialTheme.colorScheme.outline.copy(alpha = 0.5f)),
                                            modifier = Modifier
                                                .size(72.dp)
                                                .testTag("pin_digit_$key")
                                        ) {
                                            Box(contentAlignment = Alignment.Center) {
                                                Text(
                                                    text = key,
                                                    style = MaterialTheme.typography.headlineSmall,
                                                    fontWeight = FontWeight.SemiBold,
                                                    color = MaterialTheme.colorScheme.onSurface
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }
                    }
                }

                bottomContent()
            }
        }
    }
}
