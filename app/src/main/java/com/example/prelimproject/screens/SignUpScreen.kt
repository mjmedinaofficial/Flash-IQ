package com.example.prelimproject.screens

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.prelimproject.models.User
import com.example.prelimproject.models.UserViewModel
import com.example.prelimproject.models.firebaseErrorMessage
import com.example.prelimproject.ui.components.IosAvatar
import com.example.prelimproject.ui.components.IosBackButton
import com.example.prelimproject.ui.components.IosHairline
import com.example.prelimproject.ui.components.IosLargeTitlePage
import com.example.prelimproject.ui.components.IosPrimaryButton
import com.example.prelimproject.ui.components.IosSection
import com.example.prelimproject.ui.components.IosTextField
import com.example.prelimproject.ui.theme.Ios
import com.example.prelimproject.ui.theme.IosType
import kotlinx.coroutines.launch

@Composable
fun SignUpScreen(
    userViewModel: UserViewModel,
    onSignUpSuccess: (User) -> Unit,
    onNavigateToLogin: () -> Unit
) {
    val c = Ios.colors
    var inputUser by remember { mutableStateOf("") }
    var inputEmail by remember { mutableStateOf("") }
    var inputPass by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun register() {
        when {
            inputUser.isBlank() || inputEmail.isBlank() || inputPass.isBlank() -> errorMessage = "Fill in every field."
            !inputEmail.contains("@") -> errorMessage = "Enter a valid email address."
            inputPass.length < 6 -> errorMessage = "Password must be at least 6 characters."
            else -> {
                isBusy = true
                errorMessage = ""
                scope.launch {
                    try {
                        userViewModel.signUp(inputUser.trim(), inputEmail.trim(), inputPass)
                            .onSuccess(onSignUpSuccess)
                            .onFailure { errorMessage = firebaseErrorMessage(it) }
                    } catch (error: Throwable) {
                        errorMessage = firebaseErrorMessage(error)
                    } finally {
                        isBusy = false
                    }
                }
            }
        }
    }

    IosLargeTitlePage(
        title = "Create Account",
        subtitle = "Register as a student",
        leading = { IosBackButton("Sign In", onNavigateToLogin) }
    ) {
        item {
            Box(Modifier.fillMaxWidth().padding(vertical = 16.dp), contentAlignment = Alignment.Center) {
                IosAvatar(inputUser.ifBlank { "?" }, size = 96.dp)
            }
        }
        item {
            IosSection(footer = "Use at least 6 characters for your password.") {
                IosTextField(inputUser, { inputUser = it; errorMessage = "" }, placeholder = "Your name", label = "Username")
                IosHairline(startIndent = 16.dp)
                IosTextField(
                    inputEmail, { inputEmail = it; errorMessage = "" },
                    placeholder = "name@school.edu",
                    label = "Email",
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
                )
                IosHairline(startIndent = 16.dp)
                IosTextField(
                    inputPass, { inputPass = it; errorMessage = "" },
                    placeholder = "Required",
                    label = "Password",
                    visualTransformation = PasswordVisualTransformation(),
                    keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done)
                )
            }
        }
        if (errorMessage != "") {
            item {
                Text(
                    errorMessage,
                    style = IosType.footnote,
                    color = c.red,
                    textAlign = TextAlign.Center,
                    modifier = Modifier.fillMaxWidth().padding(start = 32.dp, end = 32.dp, bottom = 16.dp)
                )
            }
        }
        item {
            IosPrimaryButton(
                "Create Account",
                ::register,
                loading = isBusy,
                modifier = Modifier.padding(horizontal = 16.dp)
            )
        }
    }
}
