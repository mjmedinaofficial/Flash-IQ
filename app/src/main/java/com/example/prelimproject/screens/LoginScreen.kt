package com.example.prelimproject.screens

import androidx.compose.foundation.Image
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.ui.graphics.graphicsLayer
import com.example.prelimproject.ui.components.AnimatedLoginBackground
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.requiredSize
import androidx.compose.ui.res.painterResource
import com.example.prelimproject.R
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Style
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.input.PasswordVisualTransformation
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import com.example.prelimproject.models.User
import com.example.prelimproject.models.UserViewModel
import com.example.prelimproject.models.firebaseErrorMessage
import com.example.prelimproject.ui.components.IosHairline
import com.example.prelimproject.ui.components.IosPrimaryButton
import com.example.prelimproject.ui.components.IosSection
import com.example.prelimproject.ui.components.IosTextButton
import com.example.prelimproject.ui.components.IosTextField
import com.example.prelimproject.ui.theme.Ios
import com.example.prelimproject.ui.theme.IosType
import kotlinx.coroutines.launch

/** The app icon: a yellow rounded square, like Notes on the home screen. */
@Composable
fun AppIconMark(size: Int = 92) {
    // Same artwork as the launcher icon: the adaptive layers show their middle 72 of 108 units.
    val shape = RoundedCornerShape((size * 0.24f).dp)
    Box(
        Modifier
            .size(size.dp)
            .shadow(12.dp, shape, ambientColor = Color(0xFF5856D6), spotColor = Color(0xFF5856D6))
            .clip(shape),
        contentAlignment = Alignment.Center
    ) {
        Image(
            painterResource(R.drawable.ic_launcher_background),
            contentDescription = null,
            modifier = Modifier.requiredSize((size * 1.5f).dp)
        )
        Image(
            painterResource(R.drawable.ic_launcher_foreground),
            contentDescription = "Flash IQ",
            modifier = Modifier.requiredSize((size * 1.5f).dp)
        )
    }
}

@Composable
fun LoginScreen(
    userViewModel: UserViewModel,
    onLoginSuccess: (User) -> Unit,
    onNavigateToSignUp: () -> Unit
) {
    val c = Ios.colors
    var inputEmail by remember { mutableStateOf("") }
    var inputPass by remember { mutableStateOf("") }
    var errorMessage by remember { mutableStateOf("") }
    var statusMessage by remember { mutableStateOf("") }
    var isBusy by remember { mutableStateOf(false) }
    var isResetting by remember { mutableStateOf(false) }
    val scope = rememberCoroutineScope()

    fun signIn() {
        when {
            inputEmail.isBlank() || inputPass.isBlank() -> errorMessage = "Enter your email and password."
            !inputEmail.contains("@") -> errorMessage = "Enter a valid email address."
            else -> {
                isBusy = true
                errorMessage = ""
                statusMessage = ""
                scope.launch {
                    try {
                        userViewModel.signIn(inputEmail, inputPass)
                            .onSuccess(onLoginSuccess)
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

    fun resetPassword() {
        if (inputEmail.isBlank() || !inputEmail.contains("@")) {
            statusMessage = ""
            errorMessage = "Enter your email address first."
            return
        }
        isResetting = true
        errorMessage = ""
        statusMessage = ""
        scope.launch {
            try {
                userViewModel.resetPassword(inputEmail)
                    .onSuccess { statusMessage = "Reset link sent to ${inputEmail.trim()}." }
                    .onFailure { errorMessage = firebaseErrorMessage(it) }
            } catch (error: Throwable) {
                errorMessage = firebaseErrorMessage(error)
            } finally {
                isResetting = false
            }
        }
    }

    // Entrance: the form rises and fades in once when the screen opens.
    val entrance = remember { Animatable(0f) }
    LaunchedEffect(Unit) {
        entrance.animateTo(1f, spring(dampingRatio = 0.85f, stiffness = Spring.StiffnessVeryLow))
    }
    val iconFloat = rememberInfiniteTransition(label = "iconFloat").animateFloat(
        initialValue = -1f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(3200, easing = FastOutSlowInEasing), RepeatMode.Reverse),
        label = "iconFloatT"
    )

    Box(
        Modifier
            .fillMaxSize()
            .background(c.groupedBackground)
    ) {
    AnimatedLoginBackground(Modifier.matchParentSize())
    BoxWithConstraints(
        Modifier
            .fillMaxSize()
            .statusBarsPadding()
            .navigationBarsPadding()
            .imePadding()
    ) {
    // At least screen-tall so the form sits in the vertical center; scrolls when the keyboard is up.
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.SpaceBetween,
        modifier = Modifier
            .fillMaxWidth()
            .verticalScroll(rememberScrollState())
            .heightIn(min = maxHeight)
    ) {
        // Shorter than the footer, so the form sits slightly above center (iOS optical center).
        Spacer(Modifier.height(FooterHeight - OpticalLift * 2))
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        modifier = Modifier
            .fillMaxWidth()
            .graphicsLayer {
                alpha = entrance.value.coerceIn(0f, 1f)
                translationY = (1f - entrance.value) * 40.dp.toPx()
            }
            .padding(vertical = 24.dp)
    ) {
        Box(Modifier.graphicsLayer { translationY = iconFloat.value * 4.dp.toPx() }) {
            AppIconMark()
        }
        Spacer(Modifier.height(20.dp))
        Text("Flash IQ", style = IosType.largeTitle, color = c.label)
        Text(
            "Study the flashcards your teacher assigns.",
            style = IosType.subheadline,
            color = c.secondaryLabel,
            textAlign = TextAlign.Center,
            modifier = Modifier.padding(horizontal = 40.dp)
        )
        Spacer(Modifier.height(36.dp))

        IosSection(
            footer = when {
                errorMessage != "" -> null
                statusMessage != "" -> statusMessage
                else -> null
            }
        ) {
            IosTextField(
                inputEmail,
                { inputEmail = it; errorMessage = ""; statusMessage = "" },
                placeholder = "Email",
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Email, imeAction = ImeAction.Next)
            )
            IosHairline(startIndent = 16.dp)
            IosTextField(
                inputPass,
                { inputPass = it; errorMessage = ""; statusMessage = "" },
                placeholder = "Password",
                visualTransformation = PasswordVisualTransformation(),
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Password, imeAction = ImeAction.Done)
            )
        }

        if (errorMessage != "") {
            Text(
                errorMessage,
                style = IosType.footnote,
                color = c.red,
                textAlign = TextAlign.Center,
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 32.dp, end = 32.dp, top = 0.dp, bottom = 16.dp)
            )
        }

        Column(Modifier.padding(horizontal = 16.dp)) {
            IosPrimaryButton("Sign In", ::signIn, loading = isBusy)
            Spacer(Modifier.height(4.dp))
            IosTextButton(
                if (isResetting) "Sending…" else "Forgot Password?",
                ::resetPassword,
                modifier = Modifier.fillMaxWidth(),
                enabled = !isBusy && !isResetting
            )
        }

    }

        Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.Center,
            modifier = Modifier.height(FooterHeight)
        ) {
            Text("New student?", style = IosType.subheadline, color = c.secondaryLabel)
            IosTextButton("Create Account", onNavigateToSignUp, style = IosType.subheadline, bold = true)
        }
    }
    }
    }
}

private val FooterHeight = 56.dp

/** How far above true center the sign-in form sits. */
private val OpticalLift = 24.dp
