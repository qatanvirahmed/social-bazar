package com.socialbazar.app.ui.screens

import android.app.Activity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.unit.dp
import com.facebook.CallbackManager
import com.facebook.FacebookCallback
import com.facebook.FacebookException
import com.facebook.login.LoginManager
import com.facebook.login.LoginResult
import com.google.android.gms.auth.api.signin.GoogleSignIn
import com.google.android.gms.auth.api.signin.GoogleSignInOptions
import com.google.android.gms.common.api.ApiException
import com.socialbazar.app.R
import com.socialbazar.app.data.repository.AuthRepository
import com.socialbazar.app.ui.theme.BrandOrange
import com.socialbazar.app.ui.theme.BrandTeal
import com.socialbazar.app.ui.theme.StatusDanger
import com.socialbazar.app.ui.theme.SurfaceBorder
import com.socialbazar.app.ui.theme.SurfaceWhite
import kotlinx.coroutines.launch

@Composable
fun AuthScreen(
    authRepository: AuthRepository,
    facebookCallbackManager: CallbackManager,
    onAuthSuccess: () -> Unit,
    onGuestSkip: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()

    var isSignUp by remember { mutableStateOf(false) }
    var name by remember { mutableStateOf("") }
    var email by remember { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var loading by remember { mutableStateOf(false) }
    var statusMessage by remember { mutableStateOf<String?>(null) }
    var isError by remember { mutableStateOf(false) }
    var showForgotDialog by remember { mutableStateOf(false) }
    var forgotEmail by remember { mutableStateOf("") }

    val googleWebClientId = stringResource(R.string.google_web_client_id)
    val fbNoEmailNote = stringResource(R.string.auth_fb_no_email_note)
    val resetSentMsg = stringResource(R.string.auth_reset_sent)

    val googleLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartActivityForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val task = GoogleSignIn.getSignedInAccountFromIntent(result.data)
            try {
                val account = task.getResult(ApiException::class.java)
                val idToken = account.idToken
                if (idToken != null) {
                    loading = true
                    scope.launch {
                        authRepository.signInWithGoogle(idToken)
                            .onSuccess { onAuthSuccess() }
                            .onFailure {
                                isError = true
                                statusMessage = it.localizedMessage
                            }
                        loading = false
                    }
                }
            } catch (e: ApiException) {
                isError = true
                statusMessage = e.localizedMessage
            }
        }
    }

    if (showForgotDialog) {
        AlertDialog(
            onDismissRequest = { showForgotDialog = false },
            title = { Text(stringResource(R.string.auth_forgot_password)) },
            text = {
                OutlinedTextField(
                    value = forgotEmail,
                    onValueChange = { forgotEmail = it },
                    label = { Text(stringResource(R.string.auth_email)) },
                    singleLine = true,
                    modifier = Modifier.fillMaxWidth()
                )
            },
            confirmButton = {
                Button(
                    onClick = {
                        showForgotDialog = false
                        scope.launch {
                            authRepository.sendPasswordReset(forgotEmail)
                                .onSuccess {
                                    isError = false
                                    statusMessage = resetSentMsg
                                }
                                .onFailure {
                                    isError = true
                                    statusMessage = it.localizedMessage
                                }
                        }
                    },
                    colors = ButtonDefaults.buttonColors(containerColor = BrandOrange)
                ) {
                    Text(stringResource(R.string.submit_button))
                }
            },
            dismissButton = {
                TextButton(onClick = { showForgotDialog = false }) {
                    Text(stringResource(R.string.cancel))
                }
            }
        )
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(SurfaceWhite)
            .verticalScroll(rememberScrollState())
            .padding(24.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
            TextButton(onClick = onGuestSkip) {
                Text(stringResource(R.string.auth_guest_skip), color = BrandTeal)
            }
        }

        Image(
            painter = painterResource(R.drawable.ic_social_bazar_logo),
            contentDescription = stringResource(R.string.app_name),
            modifier = Modifier.size(80.dp)
        )
        Spacer(modifier = Modifier.height(12.dp))
        Text(stringResource(R.string.auth_welcome), style = MaterialTheme.typography.headlineMedium)
        Spacer(modifier = Modifier.height(6.dp))
        Text(
            stringResource(R.string.auth_subtitle),
            style = MaterialTheme.typography.bodyMedium
        )
        Spacer(modifier = Modifier.height(20.dp))

        if (isSignUp) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text(stringResource(R.string.auth_name)) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
            Spacer(modifier = Modifier.height(12.dp))
        }

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text(stringResource(R.string.auth_email)) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text(stringResource(R.string.auth_password)) },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            modifier = Modifier.fillMaxWidth()
        )

        if (!isSignUp) {
            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.End) {
                TextButton(onClick = {
                    forgotEmail = email
                    showForgotDialog = true
                }) {
                    Text(stringResource(R.string.auth_forgot_password), color = BrandTeal)
                }
            }
        } else {
            Spacer(modifier = Modifier.height(12.dp))
        }

        statusMessage?.let { msg ->
            Surface(
                color = if (isError) Color(0xFFFEE2E2) else Color(0xFFCCFBF1),
                shape = RoundedCornerShape(8.dp),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 8.dp)
            ) {
                Text(
                    text = msg,
                    modifier = Modifier.padding(10.dp),
                    color = if (isError) StatusDanger else BrandTeal,
                    style = MaterialTheme.typography.bodyMedium
                )
            }
        }

        Button(
            onClick = {
                loading = true
                statusMessage = null
                scope.launch {
                    val result = if (isSignUp) {
                        authRepository.signUpWithEmail(name, email, password)
                    } else {
                        authRepository.signInWithEmail(email, password)
                    }
                    result
                        .onSuccess { onAuthSuccess() }
                        .onFailure {
                            isError = true
                            statusMessage = it.localizedMessage
                        }
                    loading = false
                }
            },
            enabled = !loading && email.isNotBlank() && password.length >= 6,
            modifier = Modifier
                .fillMaxWidth()
                .height(50.dp),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = BrandOrange)
        ) {
            if (loading) {
                CircularProgressIndicator(modifier = Modifier.size(20.dp), color = SurfaceWhite, strokeWidth = 2.dp)
            } else {
                Text(
                    text = stringResource(if (isSignUp) R.string.auth_sign_up else R.string.auth_sign_in)
                )
            }
        }

        TextButton(onClick = { isSignUp = !isSignUp }) {
            Text(
                text = stringResource(if (isSignUp) R.string.auth_toggle_to_signin else R.string.auth_toggle_to_signup),
                color = BrandTeal
            )
        }

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            HorizontalDivider(modifier = Modifier.weight(1f), color = SurfaceBorder)
            Text(
                text = "  ${stringResource(R.string.auth_or)}  ",
                style = MaterialTheme.typography.labelSmall,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            HorizontalDivider(modifier = Modifier.weight(1f), color = SurfaceBorder)
        }

        // Google Sign-In
        OutlinedButton(
            onClick = {
                val gso = GoogleSignInOptions.Builder(GoogleSignInOptions.DEFAULT_SIGN_IN)
                    .requestIdToken(googleWebClientId)
                    .requestEmail()
                    .build()
                val client = GoogleSignIn.getClient(context, gso)
                googleLauncher.launch(client.signInIntent)
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, SurfaceBorder)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_google),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(stringResource(R.string.auth_continue_google))
        }

        Spacer(modifier = Modifier.height(10.dp))

        // Facebook Login: public_profile + email only, works gracefully if FB returns no email
        OutlinedButton(
            onClick = {
                val loginManager = LoginManager.getInstance()
                loginManager.registerCallback(facebookCallbackManager, object : FacebookCallback<LoginResult> {
                    override fun onSuccess(result: LoginResult) {
                        loading = true
                        scope.launch {
                            authRepository.signInWithFacebook(result.accessToken.token)
                                .onSuccess { (_, missingEmail) ->
                                    if (missingEmail) {
                                        isError = false
                                        statusMessage = fbNoEmailNote
                                    }
                                    onAuthSuccess()
                                }
                                .onFailure {
                                    isError = true
                                    statusMessage = it.localizedMessage
                                }
                            loading = false
                        }
                    }

                    override fun onCancel() {}

                    override fun onError(error: FacebookException) {
                        isError = true
                        statusMessage = error.localizedMessage
                    }
                })
                (context as? Activity)?.let { activity ->
                    loginManager.logInWithReadPermissions(activity, listOf("public_profile", "email"))
                }
            },
            modifier = Modifier
                .fillMaxWidth()
                .height(48.dp),
            shape = RoundedCornerShape(12.dp),
            border = BorderStroke(1.dp, SurfaceBorder)
        ) {
            Icon(
                painter = painterResource(R.drawable.ic_facebook),
                contentDescription = null,
                tint = Color.Unspecified,
                modifier = Modifier.size(20.dp)
            )
            Spacer(modifier = Modifier.width(10.dp))
            Text(stringResource(R.string.auth_continue_facebook))
        }
    }
}
