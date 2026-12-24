package com.example.ui.screens

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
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
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Backspace
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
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
import com.example.core.AppConstants
import com.example.core.AppLanguage
import com.example.core.PinFlowMode
import com.example.core.localization.RozStrings
import com.example.ui.components.CalmTopBar
import com.example.ui.components.PrimaryBrandButton
import com.example.ui.theme.RozHisabThemeTokens

@Composable
fun PinLockScreen(
    strings: RozStrings,
    errorMessage: String?,
    lockoutSeconds: Int,
    onSubmitPin: (String) -> Unit,
    onForgotLogout: () -> Unit
) {
    var digits by remember { mutableStateOf("") }
    val locked = lockoutSeconds > 0

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
            .padding(horizontal = 24.dp, vertical = 18.dp),
        contentAlignment = Alignment.Center
    ) {
        Column(
            modifier = Modifier.widthIn(max = 380.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primaryContainer),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Rounded.Lock,
                    contentDescription = "App Locked",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }
            Spacer(Modifier.height(16.dp))
            Text(
                text = strings.pinUnlockTitle,
                style = MaterialTheme.typography.headlineMedium,
                color = MaterialTheme.colorScheme.onBackground
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.pinUnlockSubtitle,
                style = MaterialTheme.typography.bodyMedium,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(22.dp))

            PinIndicatorRow(length = digits.length, maxLength = AppConstants.PIN_MAX_LENGTH)

            Spacer(Modifier.height(10.dp))
            Text(
                text = when {
                    locked -> String.format(strings.pinTooManyAttempts, lockoutSeconds)
                    !errorMessage.isNullOrBlank() -> errorMessage
                    else -> "${digits.length} / ${AppConstants.PIN_MAX_LENGTH}"
                },
                style = MaterialTheme.typography.bodySmall,
                color = if (locked || !errorMessage.isNullOrBlank()) {
                    MaterialTheme.colorScheme.error
                } else {
                    MaterialTheme.colorScheme.onSurfaceVariant
                },
                textAlign = TextAlign.Center
            )

            Spacer(Modifier.height(20.dp))
            PinKeypad(
                enabled = !locked,
                onDigit = { d ->
                    if (digits.length < AppConstants.PIN_MAX_LENGTH) digits += d
                },
                onBackspace = {
                    if (digits.isNotEmpty()) digits = digits.dropLast(1)
                }
            )
            Spacer(Modifier.height(16.dp))
            PrimaryBrandButton(
                text = strings.submit,
                enabled = !locked && digits.length in AppConstants.PIN_MIN_LENGTH..AppConstants.PIN_MAX_LENGTH,
                onClick = {
                    val attempt = digits
                    digits = ""
                    onSubmitPin(attempt)
                },
                modifier = Modifier.testTag("pin_unlock_submit_button")
            )
            Spacer(Modifier.height(10.dp))
            TextButton(
                onClick = onForgotLogout,
                modifier = Modifier.testTag("pin_forgot_logout_button")
            ) {
                Text(
                    text = strings.forgotPinLogout,
                    style = MaterialTheme.typography.labelMedium,
                    color = MaterialTheme.colorScheme.primary,
                    textAlign = TextAlign.Center
                )
            }
        }
    }
}

private enum class PinStep {
    VERIFY_OLD,
    ENTER_NEW,
    CONFIRM_NEW
}

@Composable
fun PinSetupScreen(
    mode: PinFlowMode,
    strings: RozStrings,
    language: AppLanguage,
    verifyOldPin: (String) -> Boolean,
    onSaveNewPin: (String) -> Unit,
    onDisablePin: () -> Unit,
    onBack: () -> Unit
) {
    BackHandler(onBack = onBack)

    var step by remember(mode) {
        mutableStateOf(
            when (mode) {
                PinFlowMode.SETUP -> PinStep.ENTER_NEW
                PinFlowMode.CHANGE -> PinStep.VERIFY_OLD
                PinFlowMode.DISABLE -> PinStep.VERIFY_OLD
            }
        )
    }
    var digits by remember { mutableStateOf("") }
    var firstPin by remember { mutableStateOf("") }
    var localError by remember { mutableStateOf<String?>(null) }

    val screenTitle = when (mode) {
        PinFlowMode.SETUP -> strings.pinSetupTitle
        PinFlowMode.CHANGE -> strings.pinChangeTitle
        PinFlowMode.DISABLE -> strings.pinDisableTitle
    }
    val prompt = when (step) {
        PinStep.VERIFY_OLD -> strings.pinEnterOld
        PinStep.ENTER_NEW -> strings.pinEnterNew
        PinStep.CONFIRM_NEW -> strings.pinConfirmNew
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .statusBarsPadding()
            .navigationBarsPadding()
    ) {
        CalmTopBar(
            title = screenTitle,
            backContentDescription = strings.back,
            onBack = onBack,
            language = language
        )
        Column(
            modifier = Modifier
                .fillMaxSize()
                .widthIn(max = 380.dp)
                .align(Alignment.CenterHorizontally)
                .padding(horizontal = 24.dp, vertical = 14.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.Center
        ) {
            Text(
                text = prompt,
                style = MaterialTheme.typography.titleMedium,
                color = MaterialTheme.colorScheme.onBackground,
                textAlign = TextAlign.Center
            )
            Spacer(Modifier.height(6.dp))
            Text(
                text = strings.pinHint,
                style = MaterialTheme.typography.bodySmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(22.dp))
            PinIndicatorRow(length = digits.length, maxLength = AppConstants.PIN_MAX_LENGTH)
            Spacer(Modifier.height(10.dp))
            Text(
                text = localError ?: "${digits.length} / ${AppConstants.PIN_MAX_LENGTH}",
                style = MaterialTheme.typography.bodySmall,
                color = if (localError != null) MaterialTheme.colorScheme.error else MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(22.dp))
            PinKeypad(
                enabled = true,
                onDigit = { d ->
                    localError = null
                    if (digits.length < AppConstants.PIN_MAX_LENGTH) digits += d
                },
                onBackspace = {
                    localError = null
                    if (digits.isNotEmpty()) digits = digits.dropLast(1)
                }
            )
            Spacer(Modifier.height(18.dp))
            PrimaryBrandButton(
                text = strings.submit,
                enabled = digits.length in AppConstants.PIN_MIN_LENGTH..AppConstants.PIN_MAX_LENGTH,
                onClick = {
                    when (step) {
                        PinStep.VERIFY_OLD -> {
                            if (verifyOldPin(digits)) {
                                digits = ""
                                localError = null
                                if (mode == PinFlowMode.DISABLE) {
                                    onDisablePin()
                                } else {
                                    step = PinStep.ENTER_NEW
                                }
                            } else {
                                digits = ""
                                localError = strings.pinWrong
                            }
                        }

                        PinStep.ENTER_NEW -> {
                            firstPin = digits
                            digits = ""
                            localError = null
                            step = PinStep.CONFIRM_NEW
                        }

                        PinStep.CONFIRM_NEW -> {
                            if (digits == firstPin) {
                                onSaveNewPin(digits)
                            } else {
                                digits = ""
                                firstPin = ""
                                localError = strings.pinMismatch
                                step = PinStep.ENTER_NEW
                            }
                        }
                    }
                },
                modifier = Modifier.testTag("pin_setup_submit_button")
            )
        }
    }
}

@Composable
private fun PinIndicatorRow(length: Int, maxLength: Int) {
    val colors = RozHisabThemeTokens.colors
    val visibleSlots = maxOf(6, length).coerceAtMost(maxLength)
    Row(
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically
    ) {
        repeat(visibleSlots) { index ->
            val filled = index < length
            Box(
                modifier = Modifier
                    .size(if (visibleSlots > 8) 12.dp else 15.dp)
                    .clip(CircleShape)
                    .background(
                        if (filled) MaterialTheme.colorScheme.primary
                        else colors.subtleBorder
                    )
            )
        }
    }
}

@Composable
private fun PinKeypad(
    enabled: Boolean,
    onDigit: (String) -> Unit,
    onBackspace: () -> Unit
) {
    val rows = listOf(
        listOf("1", "2", "3"),
        listOf("4", "5", "6"),
        listOf("7", "8", "9"),
        listOf("", "0", "DEL")
    )
    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        rows.forEach { row ->
            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                row.forEach { key ->
                    when (key) {
                        "" -> Spacer(Modifier.size(68.dp))
                        "DEL" -> Surface(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(CircleShape)
                                .clickable(enabled = enabled, onClick = onBackspace)
                                .testTag("pin_key_backspace"),
                            shape = CircleShape,
                            color = RozHisabThemeTokens.colors.softCardElevated
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(
                                    imageVector = Icons.AutoMirrored.Rounded.Backspace,
                                    contentDescription = "Delete digit",
                                    tint = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }

                        else -> Surface(
                            modifier = Modifier
                                .size(68.dp)
                                .clip(RoundedCornerShape(34.dp))
                                .clickable(enabled = enabled) { onDigit(key) }
                                .testTag("pin_key_$key"),
                            shape = RoundedCornerShape(34.dp),
                            color = RozHisabThemeTokens.colors.softCard,
                            border = BorderStroke(1.dp, RozHisabThemeTokens.colors.subtleBorder)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Text(
                                    text = key,
                                    style = MaterialTheme.typography.headlineSmall.copy(fontWeight = FontWeight.SemiBold),
                                    color = MaterialTheme.colorScheme.onBackground
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}
