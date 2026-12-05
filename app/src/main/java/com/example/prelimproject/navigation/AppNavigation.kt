package com.example.prelimproject.navigation

import androidx.compose.animation.core.CubicBezierEasing
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import com.example.prelimproject.screens.Onboarding
import com.example.prelimproject.screens.OnboardingScreen
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.example.prelimproject.models.FlashcardViewModel
import com.example.prelimproject.models.GroupViewModel
import com.example.prelimproject.screens.QuizScreen
import com.example.prelimproject.platform.rememberIsOnline
import com.example.prelimproject.ui.components.OfflineBanner
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import com.example.prelimproject.models.Roles
import com.example.prelimproject.models.StudyProgressViewModel
import com.example.prelimproject.models.SubjectViewModel
import com.example.prelimproject.models.UserViewModel
import com.example.prelimproject.screens.AdminDeckScreen
import com.example.prelimproject.screens.AdminScreen
import com.example.prelimproject.screens.AppIconMark
import com.example.prelimproject.screens.CardEditorScreen
import com.example.prelimproject.screens.DeckScreen
import com.example.prelimproject.screens.LoginScreen
import com.example.prelimproject.screens.SettingsScreen
import com.example.prelimproject.screens.SignUpScreen
import com.example.prelimproject.screens.StudentHomeScreen
import com.example.prelimproject.screens.StudyMode
import com.example.prelimproject.screens.StudyScreen
import com.example.prelimproject.ui.theme.Ios
import com.example.prelimproject.ui.theme.IosType
import com.google.firebase.FirebaseApp

private object Routes {
    const val LOGIN = "login"
    const val SIGN_UP = "signup"
    const val HOME = "home"
    const val SETTINGS = "settings"
    const val DECK = "deck/{subjectId}"
    const val STUDY = "study/{subjectId}?mode={mode}"
    const val ADMIN = "admin"
    const val QUIZ = "quiz/{subjectId}"
    const val ADMIN_DECK = "admin_deck/{subjectId}"
    const val CARD_EDITOR = "card_editor?cardId={cardId}&subjectId={subjectId}"

    fun deck(id: String) = "deck/$id"
    fun study(id: String, mode: String) = "study/$id?mode=$mode"
    fun adminDeck(id: String) = "admin_deck/$id"
    fun quiz(id: String) = "quiz/$id"
    fun cardEditor(cardId: String, subjectId: String) = "card_editor?cardId=$cardId&subjectId=$subjectId"
}

/** UIKit's navigation push curve. */
private val IosEasing = CubicBezierEasing(0.2f, 0.9f, 0.25f, 1f)
private const val PUSH_MS = 420
private const val MODAL_MS = 440

@Composable
fun AppNavigation() {
    val context = LocalContext.current

    // First launch: show the welcome tour once, then fade into the app.
    var onboarded by remember { mutableStateOf(Onboarding.isDone(context)) }
    if (!onboarded) {
        OnboardingScreen(onFinish = {
            Onboarding.markDone(context)
            onboarded = true
        })
        return
    }

    // Without google-services.json Firebase never initializes, and every
    // Firestore call would crash. Show the setup instructions instead.
    if (FirebaseApp.getApps(context).isEmpty()) {
        FirebaseSetupScreen()
        return
    }

    val userViewModel: UserViewModel = viewModel()
    val subjectViewModel: SubjectViewModel = viewModel()
    val flashcardViewModel: FlashcardViewModel = viewModel()
    val progress: StudyProgressViewModel = viewModel()
    val groupViewModel: GroupViewModel = viewModel()

    if (userViewModel.isRestoringSession) {
        SessionLoadingScreen()
        return
    }

    val navController = rememberNavController()

    val startDestination = remember {
        when (userViewModel.currentUser?.role) {
            Roles.ADMIN -> Routes.ADMIN
            null -> Routes.LOGIN
            else -> Routes.HOME
        }
    }

    LaunchedEffect(userViewModel.currentUser?.id) {
        if (userViewModel.currentUser?.role == Roles.ADMIN) {
            userViewModel.seedDemoDataIfNeeded()
        }
    }

    val logout: () -> Unit = {
        userViewModel.signOut()
        navController.navigate(Routes.LOGIN) {
            popUpTo(navController.graph.id) { inclusive = true }
        }
    }

    NavHost(
        navController = navController,
        startDestination = startDestination,
        // Push: the new page slides over a parallax-shifted, slightly dimmed page.
        enterTransition = { slideInHorizontally(tween(PUSH_MS, easing = IosEasing)) { it } },
        exitTransition = {
            slideOutHorizontally(tween(PUSH_MS, easing = IosEasing)) { -it / 3 } +
                fadeOut(tween(PUSH_MS), targetAlpha = 0.7f)
        },
        popEnterTransition = {
            slideInHorizontally(tween(PUSH_MS, easing = IosEasing)) { -it / 3 } +
                fadeIn(tween(PUSH_MS), initialAlpha = 0.7f)
        },
        popExitTransition = { slideOutHorizontally(tween(PUSH_MS, easing = IosEasing)) { it } }
    ) {
        composable(Routes.LOGIN) {
            LoginScreen(
                userViewModel = userViewModel,
                onLoginSuccess = { user ->
                    val destination = if (user.role == Roles.ADMIN) Routes.ADMIN else Routes.HOME
                    navController.navigate(destination) { popUpTo(Routes.LOGIN) { inclusive = true } }
                },
                onNavigateToSignUp = { navController.navigate(Routes.SIGN_UP) }
            )
        }

        composable(Routes.SIGN_UP) {
            SignUpScreen(
                userViewModel = userViewModel,
                onSignUpSuccess = {
                    navController.navigate(Routes.HOME) { popUpTo(navController.graph.id) { inclusive = true } }
                },
                onNavigateToLogin = { navController.popBackStack() }
            )
        }

        composable(Routes.HOME) {
            StudentHomeScreen(
                userViewModel = userViewModel,
                subjectViewModel = subjectViewModel,
                flashcardViewModel = flashcardViewModel,
                progress = progress,
                onOpenDeck = { navController.navigate(Routes.deck(it)) },
                onStudy = { id, mode -> navController.navigate(Routes.study(id, mode)) },
                onOpenSettings = { navController.navigate(Routes.SETTINGS) }
            )
        }

        composable(Routes.SETTINGS) {
            SettingsScreen(
                userViewModel = userViewModel,
                onBack = { navController.popBackStack() },
                onLogout = logout,
                progress = progress
            )
        }

        composable(
            Routes.DECK,
            arguments = listOf(navArgument("subjectId") { type = NavType.StringType })
        ) { entry ->
            val id = entry.arguments?.getString("subjectId") ?: ""
            DeckScreen(
                subjectId = id,
                userViewModel = userViewModel,
                subjectViewModel = subjectViewModel,
                flashcardViewModel = flashcardViewModel,
                progress = progress,
                onBack = { navController.popBackStack() },
                onStudy = { mode -> navController.navigate(Routes.study(id, mode)) },
                onQuiz = { navController.navigate(Routes.quiz(id)) }
            )
        }

        // Study sessions and the card form are presented modally (slide up), as on iOS.
        composable(
            Routes.STUDY,
            arguments = listOf(
                navArgument("subjectId") { type = NavType.StringType },
                navArgument("mode") { type = NavType.StringType; defaultValue = StudyMode.ALL }
            ),
            enterTransition = { slideInVertically(tween(MODAL_MS, easing = IosEasing)) { it } },
            exitTransition = { fadeOut(tween(200), targetAlpha = 0.9f) },
            popEnterTransition = { fadeIn(tween(200), initialAlpha = 0.9f) },
            popExitTransition = { slideOutVertically(tween(MODAL_MS, easing = IosEasing)) { it } }
        ) { entry ->
            StudyScreen(
                subjectId = entry.arguments?.getString("subjectId") ?: "",
                mode = entry.arguments?.getString("mode") ?: StudyMode.ALL,
                userViewModel = userViewModel,
                subjectViewModel = subjectViewModel,
                flashcardViewModel = flashcardViewModel,
                progress = progress,
                onClose = { navController.popBackStack() }
            )
        }

        composable(
            Routes.QUIZ,
            arguments = listOf(navArgument("subjectId") { type = NavType.StringType }),
            enterTransition = { slideInVertically(tween(MODAL_MS, easing = IosEasing)) { it } },
            exitTransition = { fadeOut(tween(200), targetAlpha = 0.9f) },
            popEnterTransition = { fadeIn(tween(200), initialAlpha = 0.9f) },
            popExitTransition = { slideOutVertically(tween(MODAL_MS, easing = IosEasing)) { it } }
        ) { entry ->
            QuizScreen(
                subjectId = entry.arguments?.getString("subjectId") ?: "",
                userViewModel = userViewModel,
                subjectViewModel = subjectViewModel,
                flashcardViewModel = flashcardViewModel,
                progress = progress,
                onClose = { navController.popBackStack() }
            )
        }

        composable(Routes.ADMIN) {
            AdminScreen(
                userViewModel = userViewModel,
                subjectViewModel = subjectViewModel,
                flashcardViewModel = flashcardViewModel,
                groupViewModel = groupViewModel,
                onOpenDeck = { navController.navigate(Routes.adminDeck(it)) },
                onLogout = logout
            )
        }

        composable(
            Routes.ADMIN_DECK,
            arguments = listOf(navArgument("subjectId") { type = NavType.StringType })
        ) { entry ->
            val id = entry.arguments?.getString("subjectId") ?: ""
            AdminDeckScreen(
                subjectId = id,
                userViewModel = userViewModel,
                subjectViewModel = subjectViewModel,
                flashcardViewModel = flashcardViewModel,
                groupViewModel = groupViewModel,
                onBack = { navController.popBackStack() },
                onEditCard = { cardId -> navController.navigate(Routes.cardEditor(cardId, id)) },
                onNewCard = { navController.navigate(Routes.cardEditor("", id)) },
                onPreview = { navController.navigate(Routes.study(id, StudyMode.ALL)) }
            )
        }

        composable(
            Routes.CARD_EDITOR,
            arguments = listOf(
                navArgument("cardId") { type = NavType.StringType; defaultValue = "" },
                navArgument("subjectId") { type = NavType.StringType; defaultValue = "" }
            ),
            enterTransition = { slideInVertically(tween(MODAL_MS, easing = IosEasing)) { it } },
            exitTransition = { fadeOut(tween(200), targetAlpha = 0.9f) },
            popEnterTransition = { fadeIn(tween(200), initialAlpha = 0.9f) },
            popExitTransition = { slideOutVertically(tween(MODAL_MS, easing = IosEasing)) { it } }
        ) { entry ->
            CardEditorScreen(
                cardId = entry.arguments?.getString("cardId") ?: "",
                initialSubjectId = entry.arguments?.getString("subjectId") ?: "",
                userViewModel = userViewModel,
                subjectViewModel = subjectViewModel,
                flashcardViewModel = flashcardViewModel,
                onClose = { navController.popBackStack() }
            )
        }
    }

    Box(Modifier.fillMaxWidth(), contentAlignment = Alignment.TopCenter) {
        OfflineBanner(visible = !rememberIsOnline())
    }
}

@Composable
private fun SessionLoadingScreen() {
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(Ios.colors.groupedBackground),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIconMark(size = 76)
        Spacer(modifier = Modifier.height(24.dp))
        CircularProgressIndicator(color = Ios.colors.gray, strokeWidth = 2.dp)
    }
}

@Composable
private fun FirebaseSetupScreen() {
    val c = Ios.colors
    Column(
        modifier = Modifier
            .fillMaxSize()
            .background(c.groupedBackground)
            .padding(32.dp),
        verticalArrangement = Arrangement.Center,
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        AppIconMark(size = 76)
        Spacer(modifier = Modifier.height(20.dp))
        Text("Connect Firebase", style = IosType.title1, color = c.label)
        Spacer(modifier = Modifier.height(10.dp))
        Text(
            "This build has no Firebase configuration, so the app cannot reach Firestore yet.",
            style = IosType.subheadline,
            color = c.secondaryLabel,
            textAlign = TextAlign.Center
        )
        Spacer(modifier = Modifier.height(14.dp))
        Text(
            "Create a Firebase project, add an Android app with the package name " +
                "com.example.prelimproject, download google-services.json into the app/ " +
                "folder, enable Cloud Firestore, then rebuild and reinstall.",
            style = IosType.footnote,
            color = c.secondaryLabel,
            textAlign = TextAlign.Center
        )
    }
}
