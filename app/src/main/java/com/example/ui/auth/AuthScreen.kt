package com.example.ui.auth

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Shield
import androidx.compose.material.icons.filled.Visibility
import androidx.compose.material.icons.filled.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.input.VisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.core.i18n.AppLanguage
import com.example.core.i18n.LocalAppStrings
import com.example.data.prefs.UserPrefsState
import com.example.ui.AuthUiState
import com.example.ui.theme.GlassCard
import com.example.ui.theme.LocalYawmiColors
import com.example.ui.theme.LuxuryAtmosphereBackground

@Composable
fun AuthScreen(
    prefs: UserPrefsState,
    authState: AuthUiState,
    onCreateAccount: (username: String, password: String, question: String, answer: String) -> Unit,
    onSignIn: (username: String, password: String, errorMsg: String) -> Unit,
    onRecoverPassword: (answer: String, newPassword: String, invalidMsg: String, successMsg: String) -> Unit,
    onToggleLanguage: (AppLanguage) -> Unit,
    onClearFeedback: () -> Unit,
) {
    val strings = LocalAppStrings.current
    val colors = LocalYawmiColors.current
    val isSetup = !prefs.hasAccount

    var username by remember(prefs.username) { mutableStateOf(prefs.username) }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var recoveryQuestion by remember { mutableStateOf("") }
    var recoveryAnswer by remember { mutableStateOf("") }
    var passwordVisible by remember { mutableStateOf(false) }
    var localError by remember { mutableStateOf<String?>(null) }
    var showRecoveryDialog by remember { mutableStateOf(false) }

    LuxuryAtmosphereBackground {
        Box(
            modifier = Modifier
                .fillMaxSize()
                .statusBarsPadding()
                .imePadding()
                .padding(horizontal = 20.dp),
        ) {
            Column(
                modifier = Modifier
                    .align(Alignment.Center)
                    .widthIn(max = 520.dp)
                    .verticalScroll(rememberScrollState())
                    .padding(vertical = 24.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.End,
                ) {
                    TextButton(
                        onClick = {
                            onToggleLanguage(if (prefs.language == AppLanguage.AR) AppLanguage.EN else AppLanguage.AR)
                        },
                        modifier = Modifier.testTag("auth_language_toggle"),
                    ) {
                        Text(
                            text = if (prefs.language == AppLanguage.AR) "EN" else "عربي",
                            color = colors.goldAccent,
                            fontWeight = FontWeight.Bold,
                        )
                    }
                }
                // YAWMI Emblem
                Box(modifier = Modifier.size(72.dp), contentAlignment = Alignment.Center) {
                    Canvas(modifier = Modifier.fillMaxSize()) {
                        val cx = size.width / 2f
                        val cy = size.height / 2f
                        val r = size.minDimension * 0.42f
                        val diamond = Path().apply {
                            moveTo(cx, cy - r)
                            lineTo(cx + r * 0.85f, cy)
                            lineTo(cx, cy + r)
                            lineTo(cx - r * 0.85f, cy)
                            close()
                        }
                        drawPath(
                            diamond,
                            brush = Brush.linearGradient(listOf(colors.goldAccent, colors.lavenderAccent)),
                        )
                    }
                    Icon(
                        imageVector = Icons.Filled.Shield,
                        contentDescription = strings.appName,
                        tint = MaterialTheme.colorScheme.onPrimary,
                        modifier = Modifier.size(28.dp),
                    )
                }

                Spacer(modifier = Modifier.height(14.dp))
                Text(
                    text = strings.appName,
                    style = MaterialTheme.typography.headlineMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                    fontWeight = FontWeight.Bold,
                )
                Spacer(modifier = Modifier.height(6.dp))
                Text(
                    text = if (isSetup) strings.createAccountTitle else strings.loginTitle,
                    style = MaterialTheme.typography.titleLarge,
                    color = colors.goldAccent,
                    textAlign = TextAlign.Center,
                )
                Spacer(modifier = Modifier.height(4.dp))
                Text(
                    text = if (isSetup) strings.createAccountSubtitle else strings.loginSubtitle,
                    style = MaterialTheme.typography.bodyMedium,
                    color = colors.mutedText,
                    textAlign = TextAlign.Center,
                )

                Spacer(modifier = Modifier.height(22.dp))

                GlassCard(modifier = Modifier.fillMaxWidth()) {
                    Column(
                        modifier = Modifier.padding(20.dp),
                        verticalArrangement = Arrangement.spacedBy(14.dp),
                    ) {
                        OutlinedTextField(
                            value = username,
                            onValueChange = {
                                username = it
                                localError = null
                                onClearFeedback()
                            },
                            label = { Text(strings.usernameLabel) },
                            leadingIcon = { Icon(Icons.Filled.Person, contentDescription = null) },
                            singleLine = true,
                            keyboardOptions = KeyboardOptions(imeAction = ImeAction.Next),
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_username_input"),
                        )

                        OutlinedTextField(
                            value = password,
                            onValueChange = {
                                password = it
                                localError = null
                                onClearFeedback()
                            },
                            label = { Text(strings.passwordLabel) },
                            leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                            trailingIcon = {
                                IconButton(
                                    onClick = { passwordVisible = !passwordVisible },
                                    modifier = Modifier.testTag("auth_toggle_password_visibility"),
                                ) {
                                    Icon(
                                        imageVector = if (passwordVisible) Icons.Filled.VisibilityOff else Icons.Filled.Visibility,
                                        contentDescription = if (passwordVisible) strings.hidePasswordDesc else strings.showPasswordDesc,
                                    )
                                }
                            },
                            visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                            keyboardOptions = KeyboardOptions(
                                keyboardType = KeyboardType.Password,
                                imeAction = if (isSetup) ImeAction.Next else ImeAction.Done,
                            ),
                            singleLine = true,
                            modifier = Modifier
                                .fillMaxWidth()
                                .testTag("auth_password_input"),
                        )

                        if (isSetup) {
                            OutlinedTextField(
                                value = confirmPassword,
                                onValueChange = {
                                    confirmPassword = it
                                    localError = null
                                },
                                label = { Text(strings.confirmPasswordLabel) },
                                leadingIcon = { Icon(Icons.Filled.Lock, contentDescription = null) },
                                visualTransformation = if (passwordVisible) VisualTransformation.None else PasswordVisualTransformation(),
                                keyboardOptions = KeyboardOptions(
                                    keyboardType = KeyboardType.Password,
                                    imeAction = ImeAction.Next,
                                ),
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_confirm_password_input"),
                            )

                            OutlinedTextField(
                                value = recoveryQuestion,
                                onValueChange = {
                                    recoveryQuestion = it
                                    localError = null
                                },
                                label = { Text(strings.recoveryQuestionLabel) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_recovery_question_input"),
                            )

                            OutlinedTextField(
                                value = recoveryAnswer,
                                onValueChange = {
                                    recoveryAnswer = it
                                    localError = null
                                },
                                label = { Text(strings.recoveryAnswerLabel) },
                                singleLine = true,
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .testTag("auth_recovery_answer_input"),
                            )
                        }

                        val displayError = localError ?: authState.authError
                        AnimatedVisibility(visible = displayError != null) {
                            Text(
                                text = displayError.orEmpty(),
                                color = colors.danger,
                                style = MaterialTheme.typography.bodyMedium,
                                modifier = Modifier.testTag("auth_error_text"),
                            )
                        }

                        AnimatedVisibility(visible = authState.infoMessage != null) {
                            Text(
                                text = authState.infoMessage.orEmpty(),
                                color = colors.success,
                                style = MaterialTheme.typography.bodyMedium,
                            )
                        }

                        Button(
                            onClick = {
                                if (isSetup) {
                                    when {
                                        username.isBlank() -> localError = strings.errEmptyUsername
                                        password.length < 6 -> localError = strings.errShortPassword
                                        password != confirmPassword -> localError = strings.errPasswordMismatch
                                        recoveryQuestion.isBlank() || recoveryAnswer.isBlank() -> {
                                            localError = strings.errRecoveryEmpty
                                        }
                                        else -> onCreateAccount(username, password, recoveryQuestion, recoveryAnswer)
                                    }
                                } else {
                                    when {
                                        username.isBlank() -> localError = strings.errEmptyUsername
                                        password.isEmpty() -> localError = strings.errInvalidCredentials
                                        else -> onSignIn(username, password, strings.errInvalidCredentials)
                                    }
                                }
                            },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(52.dp)
                                .testTag("auth_submit_button"),
                            shape = RoundedCornerShape(16.dp),
                            colors = ButtonDefaults.buttonColors(
                                containerColor = MaterialTheme.colorScheme.primary,
                                contentColor = MaterialTheme.colorScheme.onPrimary,
                            ),
                        ) {
                            Text(
                                text = if (isSetup) strings.createAccountBtn else strings.signInBtn,
                                style = MaterialTheme.typography.labelLarge,
                                fontWeight = FontWeight.Bold,
                            )
                        }

                        if (!isSetup && prefs.recoveryQuestion.isNotBlank()) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.Center,
                            ) {
                                TextButton(
                                    onClick = { showRecoveryDialog = true },
                                    modifier = Modifier.testTag("auth_forgot_password_button"),
                                ) {
                                    Text(
                                        text = strings.forgotPasswordBtn,
                                        color = colors.lavenderAccent,
                                        style = MaterialTheme.typography.labelMedium,
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showRecoveryDialog) {
        var answerInput by remember { mutableStateOf("") }
        var newPassInput by remember { mutableStateOf("") }
        var dlgError by remember { mutableStateOf<String?>(null) }

        AlertDialog(
            onDismissRequest = { showRecoveryDialog = false },
            title = { Text(strings.recoverTitle) },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text(
                        text = prefs.recoveryQuestion,
                        style = MaterialTheme.typography.titleMedium,
                        color = colors.goldAccent,
                    )
                    OutlinedTextField(
                        value = answerInput,
                        onValueChange = { answerInput = it; dlgError = null },
                        label = { Text(strings.recoveryAnswerLabel) },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    OutlinedTextField(
                        value = newPassInput,
                        onValueChange = { newPassInput = it; dlgError = null },
                        label = { Text(strings.newPasswordLabel) },
                        visualTransformation = PasswordVisualTransformation(),
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    if (dlgError != null) {
                        Text(dlgError!!, color = colors.danger, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        if (newPassInput.length < 6) {
                            dlgError = strings.errShortPassword
                        } else {
                            onRecoverPassword(
                                answerInput,
                                newPassInput,
                                strings.errRecoveryFailed,
                                strings.passwordUpdatedMsg,
                            )
                            showRecoveryDialog = false
                        }
                    },
                ) {
                    Text(strings.resetPasswordBtn)
                }
            },
            dismissButton = {
                TextButton(onClick = { showRecoveryDialog = false }) {
                    Text(strings.cancelBtn)
                }
            },
        )
    }
}
