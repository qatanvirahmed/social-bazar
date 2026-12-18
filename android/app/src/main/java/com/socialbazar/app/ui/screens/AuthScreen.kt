package com.socialbazar.app.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.unit.dp
import com.socialbazar.app.R
import com.socialbazar.app.data.repository.BazarRepository
import com.socialbazar.app.ui.components.DraftInputField
import com.socialbazar.app.ui.components.OrangeGlowButton
import com.socialbazar.app.ui.theme.*
import kotlinx.coroutines.launch

/**
 * Login (1000080944, 1000080945) & Sign up (1000080946) matched faithfully to the draft screenshots.
 */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(
    repository: BazarRepository,
    onAuthenticated: () -> Unit,
    onContinueAsGuest: () -> Unit
) {
    val scope = rememberCoroutineScope()
    var isSignUp by remember { mutableStateOf(false) }
    var fullName by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    var isLoading by remember { mutableStateOf(false) }
    var errorMessage by remember { mutableStateOf<String?>(null) }

    var showRecoverySheet by remember { mutableStateOf(false) }
    var resetEmail by remember { mutableStateOf("") }
    var resetStatus by remember { mutableStateOf<String?>(null) }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(PureWhite)
            .safeDrawingPadding()
            .verticalScroll(rememberScrollState())
            .padding(horizontal = 24.dp, vertical = 28.dp),
        verticalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Spacer(modifier = Modifier.height(12.dp))
            Text(
                text = if (isSignUp) "Sign up" else "Welcome Back!",
                style = MaterialTheme.typography.displaySmall,
                fontWeight = FontWeight.Bold,
                color = SlateInk
            )
            Spacer(modifier = Modifier.height(8.dp))
            Text(
                text = if (isSignUp) {
                    "Welcome! Please enter your Name, email and password to create your account."
                } else {
                    "Happy to see you again! Please enter your email and password to login to your account."
                },
                style = MaterialTheme.typography.bodyMedium,
                color = SlateMuted
            )
            Spacer(modifier = Modifier.height(26.dp))

            if (isSignUp) {
                DraftInputField(
                    value = fullName,
                    onValueChange = { fullName = it },
                    label = "Full Name"
                )
                Spacer(modifier = Modifier.height(12.dp))
            }

            DraftInputField(
                value = email,
                onValueChange = { email = it },
                label = "Email Address",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
            )
            Spacer(modifier = Modifier.height(12.dp))

            DraftInputField(
                value = password,
                onValueChange = { password = it },
                label = "Your Password",
                isPassword = true
            )

            if (isSignUp) {
                Spacer(modifier = Modifier.height(12.dp))
                DraftInputField(
                    value = confirmPassword,
                    onValueChange = { confirmPassword = it },
                    label = "Re-enter Password",
                    isPassword = true
                )
                Spacer(modifier = Modifier.height(20.dp))
            } else {
                Box(
                    modifier = Modifier.fillMaxWidth().padding(top = 10.dp, bottom = 20.dp),
                    contentAlignment = Alignment.CenterEnd
                ) {
                    Text(
                        text = "Recovery Password",
                        style = MaterialTheme.typography.bodySmall,
                        color = SlateMuted,
                        fontWeight = FontWeight.Medium,
                        modifier = Modifier.clickable {
                            resetEmail = email
                            resetStatus = null
                            showRecoverySheet = true
                        }
                    )
                }
            }

            if (errorMessage != null) {
                Text(
                    text = errorMessage ?: "",
                    style = MaterialTheme.typography.bodySmall,
                    color = DangerRed,
                    modifier = Modifier.padding(bottom = 10.dp)
                )
            }

            OrangeGlowButton(
                text = if (isSignUp) "Sign up" else "Login",
                isLoading = isLoading,
                onClick = {
                    errorMessage = null
                    if (email.isBlank() || password.length < 6) {
                        errorMessage = "Please enter a valid email and password (min 6 characters)."
                        return@OrangeGlowButton
                    }
                    if (isSignUp && password != confirmPassword) {
                        errorMessage = "Passwords do not match."
                        return@OrangeGlowButton
                    }
                    isLoading = true
                    scope.launch {
                        val res = if (isSignUp) {
                            repository.signUpWithEmail(fullName.ifBlank { "Member" }, email, password)
                        } else {
                            repository.signInWithEmail(email, password)
                        }
                        isLoading = false
                        res.onSuccess { onAuthenticated() }
                            .onFailure { errorMessage = it.localizedMessage ?: "Authentication failed." }
                    }
                }
            )

            Spacer(modifier = Modifier.height(22.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically
            ) {
                HorizontalDivider(modifier = Modifier.weight(1f), color = SlateBorder)
                Text(
                    text = "   Or   ",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
                HorizontalDivider(modifier = Modifier.weight(1f), color = SlateBorder)
            }
            Spacer(modifier = Modifier.height(18.dp))

            SocialOutlineButton(
                text = "Login with Google",
                iconRes = R.drawable.ic_google,
                iconTint = Orange600,
                onClick = {
                    errorMessage = "Google Sign-In uses google_web_client_id configured in strings.xml."
                }
            )
            Spacer(modifier = Modifier.height(12.dp))
            SocialOutlineButton(
                text = "Continue with Facebook",
                iconRes = R.drawable.ic_facebook,
                iconTint = Color(0xFF1877F2),
                onClick = {
                    errorMessage = "Facebook Login connects via Firebase Auth App ID."
                }
            )
        }

        Column(
            modifier = Modifier.fillMaxWidth().padding(top = 28.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            Row(
                horizontalArrangement = Arrangement.Center,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (isSignUp) "Already have an account? " else "Don't have an account? ",
                    style = MaterialTheme.typography.bodySmall,
                    color = SlateMuted
                )
                Text(
                    text = if (isSignUp) "Login" else "Sign up",
                    style = MaterialTheme.typography.bodySmall,
                    fontWeight = FontWeight.SemiBold,
                    color = Orange600,
                    modifier = Modifier.clickable {
                        isSignUp = !isSignUp
                        errorMessage = null
                    }
                )
            }
            Text(
                text = "Continue as Guest",
                style = MaterialTheme.typography.labelSmall,
                color = SlateSubtle,
                modifier = Modifier
                    .clip(RoundedCornerShape(8.dp))
                    .clickable(onClick = onContinueAsGuest)
                    .padding(horizontal = 12.dp, vertical = 4.dp)
            )
        }
    }

    if (showRecoverySheet) {
        ModalBottomSheet(
            onDismissRequest = { showRecoverySheet = false },
            shape = RoundedCornerShape(topStart = 28.dp, topEnd = 28.dp),
            containerColor = PureWhite
        ) {
            Column(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 32.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                Text("Recovery Password", style = MaterialTheme.typography.headlineSmall, color = SlateInk)
                Text(
                    "Enter your email address and we will send you a password reset link.",
                    style = MaterialTheme.typography.bodyMedium,
                    color = SlateMuted
                )
                DraftInputField(
                    value = resetEmail,
                    onValueChange = { resetEmail = it },
                    label = "Email Address",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email)
                )
                if (resetStatus != null) {
                    Text(resetStatus ?: "", style = MaterialTheme.typography.bodySmall, color = Teal600)
                }
                Spacer(modifier = Modifier.height(4.dp))
                OrangeGlowButton(
                    text = "Send Reset Link",
                    onClick = {
                        scope.launch {
                            repository.sendPasswordReset(resetEmail)
                                .onSuccess { resetStatus = "Reset link sent. Check your email inbox." }
                                .onFailure { resetStatus = it.localizedMessage ?: "Failed to send reset link." }
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun SocialOutlineButton(
    text: String,
    iconRes: Int,
    iconTint: Color,
    onClick: () -> Unit
) {
    Row(
        modifier = Modifier
            .fillMaxWidth()
            .height(52.dp)
            .clip(RoundedCornerShape(14.dp))
            .background(PureWhite)
            .border(1.dp, SlateBorder, RoundedCornerShape(14.dp))
            .clickable(onClick = onClick),
        horizontalArrangement = Arrangement.Center,
        verticalAlignment = Alignment.CenterVertically
    ) {
        Icon(
            painter = painterResource(iconRes),
            contentDescription = null,
            tint = iconTint,
            modifier = Modifier.size(20.dp)
        )
        Spacer(modifier = Modifier.width(10.dp))
        Text(
            text = text,
            style = MaterialTheme.typography.bodyMedium,
            fontWeight = FontWeight.SemiBold,
            color = SlateInk
        )
    }
}
