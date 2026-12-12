package com.example.ui.auth

import android.app.Activity
import android.content.Context
import android.content.ContextWrapper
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
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Phone
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.SegmentedButton
import androidx.compose.material3.SegmentedButtonDefaults
import androidx.compose.material3.SingleChoiceSegmentedButtonRow
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle

/** Sign-in / sign-up screen offering email/password, Google, and phone authentication. */
@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun AuthScreen(viewModel: AuthViewModel) {
    val ui by viewModel.ui.collectAsStateWithLifecycle()
    val context = LocalContext.current

    Surface(modifier = Modifier.fillMaxSize(), color = MaterialTheme.colorScheme.background) {
        Box(contentAlignment = Alignment.TopCenter) {
            Column(
                modifier = Modifier
                    .widthIn(max = 480.dp)
                    .fillMaxWidth()
                    .verticalScroll(rememberScrollState())
                    .padding(horizontal = 24.dp, vertical = 48.dp),
                verticalArrangement = Arrangement.spacedBy(16.dp),
                horizontalAlignment = Alignment.CenterHorizontally,
            ) {
                Text(
                    "BENNU OCEAN GENESIS",
                    style = MaterialTheme.typography.headlineSmall,
                    color = MaterialTheme.colorScheme.primary,
                )
                Text(
                    if (ui.isSignUp && ui.method == AuthMethod.EMAIL) "Create your account" else "Sign in to continue",
                    style = MaterialTheme.typography.titleMedium,
                    color = MaterialTheme.colorScheme.onBackground,
                )

                Button(
                    onClick = { viewModel.signInWithGoogle(context) },
                    enabled = !ui.loading,
                    modifier = Modifier.fillMaxWidth().testTag("google_sign_in_button"),
                ) {
                    Icon(Icons.Filled.AccountCircle, contentDescription = null, modifier = Modifier.size(18.dp))
                    Spacer(Modifier.size(8.dp))
                    Text("Continue with Google")
                }

                Row(verticalAlignment = Alignment.CenterVertically) {
                    HorizontalDivider(Modifier.weight(1f))
                    Text("  or  ", style = MaterialTheme.typography.labelMedium)
                    HorizontalDivider(Modifier.weight(1f))
                }

                SingleChoiceSegmentedButtonRow(Modifier.fillMaxWidth()) {
                    AuthMethod.entries.forEachIndexed { index, method ->
                        SegmentedButton(
                            selected = ui.method == method,
                            onClick = { viewModel.setMethod(method) },
                            shape = SegmentedButtonDefaults.itemShape(index, AuthMethod.entries.size),
                            icon = {
                                Icon(
                                    if (method == AuthMethod.EMAIL) Icons.Filled.Email else Icons.Filled.Phone,
                                    contentDescription = null,
                                    modifier = Modifier.size(18.dp),
                                )
                            },
                            modifier = Modifier.testTag("auth_method_${method.name.lowercase()}"),
                        ) { Text(if (method == AuthMethod.EMAIL) "Email" else "Phone") }
                    }
                }

                when (ui.method) {
                    AuthMethod.EMAIL -> EmailForm(ui, viewModel)
                    AuthMethod.PHONE -> PhoneForm(ui, viewModel, context)
                }

                if (ui.loading) CircularProgressIndicator(Modifier.size(28.dp))
                ui.error?.let {
                    Text(it, color = MaterialTheme.colorScheme.error, textAlign = TextAlign.Center)
                }
                ui.info?.let {
                    Text(it, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                }
            }
        }
    }
}

@Composable
private fun EmailForm(ui: AuthUiState, viewModel: AuthViewModel) {
    var name by rememberSaveable { mutableStateOf("") }
    var email by rememberSaveable { mutableStateOf("") }
    var password by rememberSaveable { mutableStateOf("") }

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        if (ui.isSignUp) {
            OutlinedTextField(
                value = name,
                onValueChange = { name = it },
                label = { Text("Name (optional)") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth().testTag("name_field"),
            )
        }
        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next),
            modifier = Modifier.fillMaxWidth().testTag("email_field"),
        )
        OutlinedTextField(
            value = password,
            onValueChange = { password = it },
            label = { Text("Password") },
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done),
            modifier = Modifier.fillMaxWidth().testTag("password_field"),
        )
        Button(
            onClick = { viewModel.submitEmail(email, password, name) },
            enabled = !ui.loading,
            modifier = Modifier.fillMaxWidth().testTag("email_submit_button"),
        ) { Text(if (ui.isSignUp) "Create account" else "Sign in") }

        Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
            TextButton(onClick = { viewModel.toggleSignUp() }) {
                Text(if (ui.isSignUp) "Have an account? Sign in" else "New here? Create account")
            }
            if (!ui.isSignUp) {
                TextButton(onClick = { viewModel.sendPasswordReset(email) }) { Text("Forgot password?") }
            }
        }
    }
}

@Composable
private fun PhoneForm(ui: AuthUiState, viewModel: AuthViewModel, context: Context) {
    var phone by rememberSaveable { mutableStateOf("") }
    var code by rememberSaveable { mutableStateOf("") }
    val activity = context.findActivity()

    Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
        OutlinedTextField(
            value = phone,
            onValueChange = { phone = it },
            label = { Text("Phone number") },
            placeholder = { Text("+18085551234") },
            singleLine = true,
            enabled = ui.verificationId == null,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Phone),
            modifier = Modifier.fillMaxWidth().testTag("phone_field"),
        )
        if (ui.verificationId == null) {
            Button(
                onClick = { activity?.let { viewModel.sendPhoneCode(it, phone) } },
                enabled = !ui.loading && activity != null,
                modifier = Modifier.fillMaxWidth().testTag("send_code_button"),
            ) { Text("Send code") }
        } else {
            OutlinedTextField(
                value = code,
                onValueChange = { if (it.length <= 6) code = it.filter(Char::isDigit) },
                label = { Text("6-digit code") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.NumberPassword),
                modifier = Modifier.fillMaxWidth().testTag("sms_code_field"),
            )
            Button(
                onClick = { viewModel.confirmPhoneCode(code) },
                enabled = !ui.loading,
                modifier = Modifier.fillMaxWidth().testTag("verify_code_button"),
            ) { Text("Verify and sign in") }
            Row(Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                TextButton(onClick = { code = ""; viewModel.resetPhone() }) { Text("Change number") }
                OutlinedButton(
                    onClick = { activity?.let { viewModel.sendPhoneCode(it, phone) } },
                    enabled = !ui.loading,
                ) { Text("Resend") }
            }
        }
        Spacer(Modifier.height(4.dp))
        Text(
            "Standard SMS rates may apply.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
        )
    }
}

private tailrec fun Context.findActivity(): Activity? = when (this) {
    is Activity -> this
    is ContextWrapper -> baseContext.findActivity()
    else -> null
}
