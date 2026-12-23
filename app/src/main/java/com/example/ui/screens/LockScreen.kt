package com.example.ui.screens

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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBarsPadding
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Backspace
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.ui.components.SainygicLogo
import com.example.ui.theme.LocalSainygicColors
import kotlinx.coroutines.launch

@Composable
fun PinLockScreen(
    onVerifyPin: suspend (String) -> Boolean,
    onUnlocked: () -> Unit
) {
    PinPadScaffold(
        title = "Sainygic Notebook",
        subtitle = "Enter your 4-digit PIN",
        showBack = false,
        onBack = {},
        recoveryQuestion = null,
        onVerifyRecovery = { false },
        onResetPinViaRecovery = {},
        onVerifyPin = onVerifyPin,
        onUnlocked = onUnlocked,
        headerContent = {
            SainygicLogo(modifier = Modifier.size(64.dp))
        }
    )
}

@Composable
fun PrivateVaultGateScreen(
    recoveryQuestion: String?,
    onVerifyPin: suspend (String) -> Boolean,
    onVerifyRecovery: suspend (String) -> Boolean,
    onResetPinViaRecovery: suspend (String) -> Unit,
    onUnlocked: () -> Unit,
    onBack: () -> Unit
) {
    PinPadScaffold(
        title = "Private Notes Vault",
        subtitle = "Enter your 4-digit Private PIN",
        showBack = true,
        onBack = onBack,
        recoveryQuestion = recoveryQuestion,
        onVerifyRecovery = onVerifyRecovery,
        onResetPinViaRecovery = onResetPinViaRecovery,
        onVerifyPin = onVerifyPin,
        onUnlocked = onUnlocked,
        headerContent = {
            Box(
                modifier = Modifier
                    .size(64.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.primary.copy(alpha = 0.14f))
                    .border(1.dp, MaterialTheme.colorScheme.primary.copy(alpha = 0.4f), CircleShape),
                contentAlignment = Alignment.Center
            ) {
                Icon(
                    imageVector = Icons.Filled.Shield,
                    contentDescription = "Private Vault",
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(32.dp)
                )
            }
        }
    )
}

@Composable
private fun PinPadScaffold(
    title: String,
    subtitle: String,
    showBack: Boolean,
    onBack: () -> Unit,
    recoveryQuestion: String?,
    onVerifyRecovery: suspend (String) -> Boolean,
    onResetPinViaRecovery: suspend (String) -> Unit,
    onVerifyPin: suspend (String) -> Boolean,
    onUnlocked: () -> Unit,
    headerContent: @Composable () -> Unit
) {
    var enteredPin by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf<String?>(null) }
    var showRecoveryDialog by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()
    val extended = LocalSainygicColors.current

    fun handleDigit(digit: String) {
        if (enteredPin.length >= 4) return
        errorMessage = null
        val updated = enteredPin + digit
        enteredPin = updated
        if (updated.length == 4) {
            scope.launch {
                val ok = onVerifyPin(updated)
                if (ok) {
                    onUnlocked()
                } else {
                    errorMessage = "Incorrect PIN. Try again."
                    enteredPin = ""
                }
            }
        }
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .systemBarsPadding()
            .padding(24.dp)
    ) {
        if (showBack) {
            IconButton(
                onClick = onBack,
                modifier = Modifier.align(Alignment.TopStart)
            ) {
                Icon(
                    imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                    contentDescription = "Back",
                    tint = MaterialTheme.colorScheme.onBackground
                )
            }
        }

        Column(
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(18.dp),
            modifier = Modifier
                .fillMaxWidth()
                .align(Alignment.Center)
        ) {
            headerContent()
            Text(
                text = title,
                style = MaterialTheme.typography.headlineSmall,
                color = MaterialTheme.colorScheme.onBackground
            )
            Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                Icon(
                    imageVector = Icons.Filled.Lock,
                    contentDescription = null,
                    tint = MaterialTheme.colorScheme.primary,
                    modifier = Modifier.size(16.dp)
                )
                Text(
                    text = subtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = extended.mutedText
                )
            }

            Row(
                horizontalArrangement = Arrangement.spacedBy(18.dp),
                modifier = Modifier.padding(vertical = 8.dp)
            ) {
                repeat(4) { index ->
                    val filled = index < enteredPin.length
                    Box(
                        modifier = Modifier
                            .size(16.dp)
                            .clip(CircleShape)
                            .background(
                                when {
                                    errorMessage != null -> extended.danger.copy(alpha = 0.4f)
                                    filled -> MaterialTheme.colorScheme.primary
                                    else -> MaterialTheme.colorScheme.surface
                                }
                            )
                            .border(
                                width = 1.5.dp,
                                color = when {
                                    errorMessage != null -> extended.danger
                                    filled -> MaterialTheme.colorScheme.primary
                                    else -> extended.border
                                },
                                shape = CircleShape
                            )
                    )
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage!!,
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.danger,
                    textAlign = TextAlign.Center
                )
            } else {
                Spacer(modifier = Modifier.height(17.dp))
            }

            val rows = listOf(
                listOf("1", "2", "3"),
                listOf("4", "5", "6"),
                listOf("7", "8", "9"),
                listOf("C", "0", "DEL")
            )
            Column(
                verticalArrangement = Arrangement.spacedBy(14.dp),
                horizontalAlignment = Alignment.CenterHorizontally
            ) {
                rows.forEach { row ->
                    Row(horizontalArrangement = Arrangement.spacedBy(22.dp)) {
                        row.forEach { key ->
                            Box(
                                modifier = Modifier
                                    .size(72.dp)
                                    .clip(CircleShape)
                                    .background(MaterialTheme.colorScheme.surface)
                                    .border(1.dp, extended.border, CircleShape)
                                    .clickable {
                                        when (key) {
                                            "C" -> {
                                                enteredPin = ""
                                                errorMessage = null
                                            }
                                            "DEL" -> {
                                                if (enteredPin.isNotEmpty()) {
                                                    enteredPin = enteredPin.dropLast(1)
                                                    errorMessage = null
                                                }
                                            }
                                            else -> handleDigit(key)
                                        }
                                    }
                                    .testTag("pin_key_$key"),
                                contentAlignment = Alignment.Center
                            ) {
                                when (key) {
                                    "DEL" -> Icon(
                                        imageVector = Icons.AutoMirrored.Filled.Backspace,
                                        contentDescription = "Backspace",
                                        tint = MaterialTheme.colorScheme.onSurface
                                    )
                                    "C" -> Text(
                                        text = "Clear",
                                        style = MaterialTheme.typography.labelMedium,
                                        color = extended.mutedText
                                    )
                                    else -> Text(
                                        text = key,
                                        style = MaterialTheme.typography.headlineMedium,
                                        fontWeight = FontWeight.Medium,
                                        color = MaterialTheme.colorScheme.onSurface
                                    )
                                }
                            }
                        }
                    }
                }
            }

            if (!recoveryQuestion.isNullOrBlank()) {
                TextButton(onClick = { showRecoveryDialog = true }) {
                    Text("Forgot Private PIN?", color = MaterialTheme.colorScheme.primary)
                }
            }
        }
    }

    if (showRecoveryDialog && !recoveryQuestion.isNullOrBlank()) {
        var answer by remember { mutableStateOf("") }
        var newPin by remember { mutableStateOf("") }
        var recError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showRecoveryDialog = false },
            containerColor = MaterialTheme.colorScheme.surface,
            title = { Text("Recover Private PIN") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(recoveryQuestion, style = MaterialTheme.typography.bodyMedium)
                    OutlinedTextField(
                        value = answer,
                        onValueChange = { answer = it },
                        label = { Text("Security Answer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) newPin = it },
                        label = { Text("New 4-digit Private PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                    if (recError != null) {
                        Text(recError!!, color = extended.danger, style = MaterialTheme.typography.bodySmall)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        scope.launch {
                            when {
                                !onVerifyRecovery(answer) -> recError = "Security answer does not match."
                                newPin.length != 4 -> recError = "New PIN must be 4 digits."
                                else -> {
                                    onResetPinViaRecovery(newPin)
                                    showRecoveryDialog = false
                                    onUnlocked()
                                }
                            }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
                ) {
                    Text("Reset & Unlock")
                }
            },
            dismissButton = {
                TextButton(onClick = { showRecoveryDialog = false }) { Text("Cancel") }
            }
        )
    }
}

enum class PinDialogMode {
    ENABLE,
    CHANGE,
    DISABLE
}

@Composable
fun PinManagementDialog(
    mode: PinDialogMode,
    onVerifyCurrentPin: suspend (String) -> Boolean,
    onSetNewPin: suspend (String) -> Unit,
    onDisablePin: suspend () -> Unit,
    onDismiss: () -> Unit
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val extended = LocalSainygicColors.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = when (mode) {
                    PinDialogMode.ENABLE -> "Enable App-Wide PIN"
                    PinDialogMode.CHANGE -> "Change App-Wide PIN"
                    PinDialogMode.DISABLE -> "Disable App-Wide PIN"
                },
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                if (mode == PinDialogMode.CHANGE || mode == PinDialogMode.DISABLE) {
                    OutlinedTextField(
                        value = currentPin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) currentPin = it },
                        label = { Text("Current 4-digit PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = extended.border
                        )
                    )
                }
                if (mode == PinDialogMode.ENABLE || mode == PinDialogMode.CHANGE) {
                    OutlinedTextField(
                        value = newPin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) newPin = it },
                        label = { Text("New 4-digit PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = extended.border
                        )
                    )
                    OutlinedTextField(
                        value = confirmPin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) confirmPin = it },
                        label = { Text("Confirm 4-digit PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth(),
                        colors = OutlinedTextFieldDefaults.colors(
                            focusedBorderColor = MaterialTheme.colorScheme.primary,
                            unfocusedBorderColor = extended.border
                        )
                    )
                }
                if (error != null) {
                    Text(
                        text = error!!,
                        style = MaterialTheme.typography.bodySmall,
                        color = extended.danger
                    )
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        when (mode) {
                            PinDialogMode.ENABLE -> {
                                when {
                                    newPin.length != 4 -> error = "PIN must be exactly 4 digits."
                                    newPin != confirmPin -> error = "PINs do not match."
                                    else -> {
                                        onSetNewPin(newPin)
                                        onDismiss()
                                    }
                                }
                            }
                            PinDialogMode.CHANGE -> {
                                when {
                                    currentPin.length != 4 || !onVerifyCurrentPin(currentPin) ->
                                        error = "Current PIN is incorrect."
                                    newPin.length != 4 -> error = "New PIN must be 4 digits."
                                    newPin != confirmPin -> error = "New PINs do not match."
                                    else -> {
                                        onSetNewPin(newPin)
                                        onDismiss()
                                    }
                                }
                            }
                            PinDialogMode.DISABLE -> {
                                if (currentPin.length != 4 || !onVerifyCurrentPin(currentPin)) {
                                    error = "Current PIN is incorrect."
                                } else {
                                    onDisablePin()
                                    onDismiss()
                                }
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text(if (mode == PinDialogMode.DISABLE) "Disable" else "Save PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) {
                Text("Cancel")
            }
        }
    )
}

@Composable
fun PrivateVaultPinSetupDialog(
    isChangeMode: Boolean,
    onVerifyCurrentVaultPin: suspend (String) -> Boolean,
    onSaveVaultPin: suspend (pin: String, question: String?, answer: String?) -> Unit,
    onDismiss: () -> Unit
) {
    var currentPin by remember { mutableStateOf("") }
    var newPin by remember { mutableStateOf("") }
    var confirmPin by remember { mutableStateOf("") }
    var question by remember { mutableStateOf("") }
    var answer by remember { mutableStateOf("") }
    var error by remember { mutableStateOf<String?>(null) }
    val scope = rememberCoroutineScope()
    val extended = LocalSainygicColors.current

    AlertDialog(
        onDismissRequest = onDismiss,
        containerColor = MaterialTheme.colorScheme.surface,
        title = {
            Text(
                text = if (isChangeMode) "Change Private Vault PIN" else "Create Private Vault PIN",
                style = MaterialTheme.typography.titleLarge
            )
        },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                Text(
                    text = "Notes moved to your Private Vault are hidden from Home, Folders, and Search.",
                    style = MaterialTheme.typography.bodySmall,
                    color = extended.mutedText
                )
                if (isChangeMode) {
                    OutlinedTextField(
                        value = currentPin,
                        onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) currentPin = it },
                        label = { Text("Current Private PIN") },
                        singleLine = true,
                        visualTransformation = PasswordVisualTransformation(),
                        keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                OutlinedTextField(
                    value = newPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) newPin = it },
                    label = { Text("4-digit Private PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = confirmPin,
                    onValueChange = { if (it.length <= 4 && it.all(Char::isDigit)) confirmPin = it },
                    label = { Text("Confirm Private PIN") },
                    singleLine = true,
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                    modifier = Modifier.fillMaxWidth()
                )
                OutlinedTextField(
                    value = question,
                    onValueChange = { question = it },
                    label = { Text("Recovery Question (Optional)") },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
                if (question.isNotBlank()) {
                    OutlinedTextField(
                        value = answer,
                        onValueChange = { answer = it },
                        label = { Text("Recovery Answer") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                }
                if (error != null) {
                    Text(error!!, color = extended.danger, style = MaterialTheme.typography.bodySmall)
                }
            }
        },
        confirmButton = {
            Button(
                onClick = {
                    scope.launch {
                        when {
                            isChangeMode && (currentPin.length != 4 || !onVerifyCurrentVaultPin(currentPin)) ->
                                error = "Current Private PIN is incorrect."
                            newPin.length != 4 -> error = "Private PIN must be 4 digits."
                            newPin != confirmPin -> error = "PINs do not match."
                            question.isNotBlank() && answer.isBlank() ->
                                error = "Please enter an answer for your recovery question."
                            else -> {
                                onSaveVaultPin(
                                    newPin,
                                    question.trim().takeIf { it.isNotEmpty() },
                                    answer.trim().takeIf { it.isNotEmpty() }
                                )
                                onDismiss()
                            }
                        }
                    }
                },
                colors = ButtonDefaults.buttonColors(containerColor = MaterialTheme.colorScheme.primary)
            ) {
                Text("Save Private PIN")
            }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}
