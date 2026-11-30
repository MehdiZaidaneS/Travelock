package com.example.travelock.ui.auth

import androidx.compose.foundation.layout.*
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.AccountCircle
import androidx.compose.material3.*
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.tooling.preview.Preview
import androidx.compose.ui.unit.dp
import com.example.travelock.ui.theme.ThemeMode
import com.example.travelock.ui.theme.TravelockTheme
import com.example.travelock.data.auth.RegistrationPasswordPolicy

/** Account credentials only. Profile details are collected after authentication. */
@Composable
fun RegisterScreen(
    onRegisterClick: (email: String, pass: String, confirmPass: String) -> Unit = { _, _, _ -> },
    onGoogleSignInClick: () -> Unit = {},
    onNavigateToLogin: () -> Unit = {},
    onNavigateBack: () -> Unit = {},
    errorMessage: String? = null,
    isLoading: Boolean = false,
    passwordError: String? = null,
    onPasswordEdited: () -> Unit = {}
) {
    var email by androidx.compose.runtime.saveable.rememberSaveable { mutableStateOf("") }
    var password by remember { mutableStateOf("") }
    var confirmPassword by remember { mutableStateOf("") }
    val missingRequirements = RegistrationPasswordPolicy.missingRequirements(password)

    AccountFormLayout(
        title = "Create Account",
        description = "Create your account first. Set up your profile after signing in.",
        onBack = onNavigateBack,
        busy = isLoading,
    ) {
        if (!errorMessage.isNullOrBlank()) {
            Card(
                colors = CardDefaults.cardColors(
                    containerColor = MaterialTheme.colorScheme.errorContainer
                ),
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(bottom = 16.dp)
            ) {
                Text(
                    text = errorMessage,
                    color = MaterialTheme.colorScheme.onErrorContainer,
                    style = MaterialTheme.typography.bodySmall,
                    modifier = Modifier.padding(12.dp)
                )
            }
        }

        OutlinedTextField(
            value = email,
            onValueChange = { email = it },
            label = { Text("Email") },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            shape = MaterialTheme.shapes.medium
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = password,
            onValueChange = { password = it; onPasswordEdited() },
            label = { Text("Password") },
            enabled = !isLoading,
            isError = passwordError != null || (password.isNotEmpty() && missingRequirements.isNotEmpty()),
            supportingText = {
                Column {
                    if (passwordError != null) Text(passwordError)
                    else if (password.isEmpty()) Text("Use at least 8 characters, with lowercase and uppercase letters, a digit and a symbol (such as !, @ or #).")
                    else if (missingRequirements.isEmpty()) Text("Password requirements met.")
                    else missingRequirements.forEach { Text("• $it") }
                }
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            shape = MaterialTheme.shapes.medium
        )

        Spacer(modifier = Modifier.height(12.dp))

        OutlinedTextField(
            value = confirmPassword,
            onValueChange = { confirmPassword = it },
            label = { Text("Confirm Password") },
            enabled = !isLoading,
            isError = confirmPassword.isNotEmpty() && confirmPassword != password,
            supportingText = {
                if (confirmPassword.isNotEmpty() && confirmPassword != password) Text("Passwords do not match.")
            },
            modifier = Modifier.fillMaxWidth(),
            singleLine = true,
            visualTransformation = PasswordVisualTransformation(),
            shape = MaterialTheme.shapes.medium
        )

        Spacer(modifier = Modifier.height(22.dp))

        AccountPrimaryButton(
            label = if (isLoading) "Please wait…" else "Create account",
            onClick = { onRegisterClick(email, password, confirmPassword) },
            enabled = !isLoading,
        )
        Spacer(Modifier.height(8.dp))
        AccountSecondaryButton(onClick = onGoogleSignInClick, enabled = !isLoading) {
            Icon(Icons.Default.AccountCircle, contentDescription = null, modifier = Modifier.padding(end = 8.dp))
            Text("Sign up with Google")
        }

        Spacer(modifier = Modifier.height(12.dp))

        TextButton(onClick = onNavigateToLogin, enabled = !isLoading) {
            Text(
                text = "Already have an account? Log In",
                color = MaterialTheme.colorScheme.primary
            )
        }
    }
}

@Preview(showBackground = true)
@Composable
fun RegisterScreenPreview() {
    TravelockTheme(themeMode = ThemeMode.LIGHT) {
        RegisterScreen()
    }
}
