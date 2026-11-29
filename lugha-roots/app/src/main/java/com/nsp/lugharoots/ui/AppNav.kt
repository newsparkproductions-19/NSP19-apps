package com.nsp.linguaroots.ui

import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.Email
import androidx.compose.material.icons.filled.Favorite
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Settings
import com.nsp.linguaroots.ui.screens.SettingsScreen
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import android.app.Activity
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.runtime.SideEffect
import androidx.compose.ui.Alignment
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.res.painterResource
import androidx.core.view.WindowCompat
import com.nsp.linguaroots.ui.theme.LocalHeaderStyle
import com.nsp.linguaroots.ui.screens.ColoursScreen
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.style.TextOverflow
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.navigation.NavBackStackEntry
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.nsp.linguaroots.AppViewModel
import com.nsp.linguaroots.R
import com.nsp.linguaroots.config.AppConfig
import com.nsp.linguaroots.content.ContentPack
import com.nsp.linguaroots.ui.screens.CommunityScreen
import com.nsp.linguaroots.ui.screens.EditProfileScreen
import com.nsp.linguaroots.ui.screens.ExploreScreen
import com.nsp.linguaroots.ui.screens.FeedbackScreen
import com.nsp.linguaroots.ui.screens.LanguagePickerScreen
import com.nsp.linguaroots.ui.screens.LearnScreen
import com.nsp.linguaroots.ui.screens.LessonScreen
import com.nsp.linguaroots.ui.screens.NoteScreen
import com.nsp.linguaroots.ui.screens.OnboardingScreen
import com.nsp.linguaroots.ui.screens.PracticeScreen
import com.nsp.linguaroots.ui.screens.ProfileScreen
import com.nsp.linguaroots.ui.screens.SavedScreen

object Routes {
    const val ONBOARDING = "onboarding"
    const val LEARN = "learn"
    const val EXPLORE = "explore"
    const val SAVED = "saved"
    const val COMMUNITY = "community"
    const val PROFILE = "profile"
    const val LANGUAGES = "languages"
    const val PROFILE_EDIT = "profile/edit"
    const val NOTE = "note/{id}"
    const val COLOURS = "profile/colours"
    const val SETTINGS = "settings"
    fun note(id: String) = "note/$id"
    const val LESSON = "lesson/{id}"
    const val PRACTICE = "practice/{id}"
    const val FEEDBACK = "feedback?type={type}&related={related}"
    const val SAVED_PRACTICE_ID = "saved"

    fun lesson(id: String) = "lesson/$id"
    fun practice(id: String) = "practice/$id"
    fun feedback(type: String?, related: String?): String {
        val parts = mutableListOf<String>()
        if (type != null) parts.add("type=$type")
        if (related != null) parts.add("related=$related")
        return if (parts.isEmpty()) "feedback" else "feedback?" + parts.joinToString("&")
    }
}

private data class Tab(val route: String, val label: Int, val icon: ImageVector)

private val tabs = listOf(
    Tab(Routes.LEARN, R.string.tab_learn, Icons.Filled.Home),
    Tab(Routes.EXPLORE, R.string.tab_explore, Icons.Filled.Search),
    Tab(Routes.SAVED, R.string.tab_saved, Icons.Filled.Favorite),
    Tab(Routes.PROFILE, R.string.tab_profile, Icons.Filled.Person),
)

private fun NavHostController.goToTab(route: String) {
    navigate(route) {
        popUpTo(Routes.LEARN) { saveState = true }
        launchSingleTop = true
        restoreState = true
    }
}

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun LinguaRootsApp(vm: AppViewModel) {
    val configState by vm.config.collectAsStateWithLifecycle()
    val packState by vm.pack.collectAsStateWithLifecycle()
    val user by vm.user.collectAsStateWithLifecycle()
    val config = configState
    val pack = packState
    if (config == null || pack == null || !user.loaded) {
        LoadingScreen()
        return
    }

    val nav = rememberNavController()
    val start = remember { if (user.onboardingDone) Routes.LEARN else Routes.ONBOARDING }
    val entry by nav.currentBackStackEntryAsState()
    val route = entry?.destination?.route
    val isTab = tabs.any { it.route == route }
    val showTopBar = route != null && route != Routes.ONBOARDING

    val header = LocalHeaderStyle.current
    val view = LocalView.current
    val bgIsLight = MaterialTheme.colorScheme.background.luminance() > 0.5f
    // Status-bar and navigation-bar icons switch between dark and light so they stay visible on the chosen colours.
    SideEffect {
        val window = (view.context as? Activity)?.window ?: return@SideEffect
        val controller = WindowCompat.getInsetsController(window, view)
        controller.isAppearanceLightStatusBars = if (showTopBar) header.isLight else bgIsLight
        controller.isAppearanceLightNavigationBars = bgIsLight
    }

    Scaffold(
        containerColor = Color.Transparent,
        contentColor = MaterialTheme.colorScheme.onBackground,
        topBar = {
            if (showTopBar) {
                Box(Modifier.background(header.brush)) {
                    TopAppBar(
                        colors = TopAppBarDefaults.topAppBarColors(
                            containerColor = Color.Transparent,
                            titleContentColor = header.ink,
                            navigationIconContentColor = header.ink,
                        ),
                        title = {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (config.features.headerLogo) {
                                    Icon(
                                        painterResource(R.drawable.ic_launcher_foreground),
                                        contentDescription = null,
                                        tint = header.ink,
                                        modifier = Modifier.size(40.dp),
                                    )
                                    Spacer(Modifier.width(4.dp))
                                }
                                Text(titleFor(route, entry, pack, config), maxLines = 1, overflow = TextOverflow.Ellipsis,
                                    color = header.ink)
                            }
                        },
                        actions = {
                            if (route != Routes.SETTINGS) {
                                IconButton(onClick = { nav.navigate(Routes.SETTINGS) { launchSingleTop = true } }) {
                                    Icon(Icons.Filled.Settings, contentDescription = stringResource(R.string.settings), tint = header.ink)
                                }
                            }
                        },
                        navigationIcon = {
                            if (!isTab) {
                                IconButton(onClick = { nav.popBackStack() }) {
                                    Icon(Icons.AutoMirrored.Filled.ArrowBack, contentDescription = stringResource(R.string.back),
                                        tint = header.ink)
                                }
                            }
                        },
                    )
                }
            }
        },
        bottomBar = {
            if (isTab) {
                NavigationBar(containerColor = MaterialTheme.colorScheme.surface, tonalElevation = 0.dp) {
                    tabs.forEach { t ->
                        NavigationBarItem(
                            selected = route == t.route,
                            onClick = { nav.goToTab(t.route) },
                            icon = { Icon(t.icon, contentDescription = null) },
                            label = { Text(stringResource(t.label), maxLines = 1, overflow = TextOverflow.Ellipsis) },
                        )
                    }
                }
            }
        },
    ) { padding ->
        NavHost(navController = nav, startDestination = start, modifier = Modifier.padding(padding)) {
            composable(Routes.ONBOARDING) {
                OnboardingScreen(config, pack) { choices ->
                    vm.finishOnboarding(choices)
                    nav.navigate(Routes.LEARN) {
                        popUpTo(Routes.ONBOARDING) { inclusive = true }
                    }
                }
            }
            composable(Routes.LEARN) {
                LearnScreen(
                    config = config,
                    pack = pack,
                    user = user,
                    onOpenLesson = { nav.navigate(Routes.lesson(it)) },
                    onChangeLanguage = { nav.navigate(Routes.LANGUAGES) },
                    onOpenSaved = { nav.goToTab(Routes.SAVED) },
                )
            }
            composable(Routes.EXPLORE) {
                ExploreScreen(
                    config = config,
                    pack = pack,
                    user = user,
                    onOpenLesson = { nav.navigate(Routes.lesson(it)) },
                    onSetActive = { vm.setLanguage(it, null) },
                    onLanguageShown = { vm.ensureLanguage(it) },
                )
            }
            composable(Routes.SAVED) {
                SavedScreen(
                    pack = pack,
                    user = user,
                    notesEnabled = config.features.notes,
                    onToggleSave = { vm.toggleSaved(it) },
                    onReview = { nav.navigate(Routes.practice(Routes.SAVED_PRACTICE_ID)) },
                    onExplore = { nav.goToTab(Routes.EXPLORE) },
                    onOpenNote = { nav.navigate(Routes.note(it)) },
                )
            }
            composable(Routes.COMMUNITY) {
                CommunityScreen(
                    config = config,
                    user = user,
                    onFeedback = { type -> nav.navigate(Routes.feedback(type, null)) },
                )
            }
            composable(Routes.PROFILE) {
                ProfileScreen(
                    config = config,
                    user = user,
                    photo = vm.avatarFile(),
                    onEditProfile = { nav.navigate(Routes.PROFILE_EDIT) },
                    onOpenCommunity = { nav.navigate(Routes.COMMUNITY) },
                    onOpenSettings = { nav.navigate(Routes.SETTINGS) { launchSingleTop = true } },
                )
            }
            composable(Routes.SETTINGS) {
                SettingsScreen(
                    config = config,
                    pack = pack,
                    user = user,
                    onChangeLanguage = { nav.navigate(Routes.LANGUAGES) },
                    onPath = { path, grade, goal -> vm.setPath(path, grade, goal) },
                    onGoal = { period, amount -> vm.setGoal(period, amount) },
                    onInterests = { vm.setInterests(it) },
                    onThemeMode = { vm.setThemeMode(it) },
                    onOpenColours = { nav.navigate(Routes.COLOURS) },
                    onEditProfile = { nav.navigate(Routes.PROFILE_EDIT) },
                    onShowIntro = {
                        vm.resetOnboarding()
                        nav.navigate(Routes.ONBOARDING) {
                            popUpTo(Routes.LEARN) { inclusive = true }
                        }
                    },
                    onCelebrate = { vm.setCelebrate(it) },
                )
            }
            composable(
                Routes.NOTE,
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { e ->
                val id = e.arguments?.getString("id").orEmpty()
                // Read the note once when the screen opens; the screen then keeps its own copy while editing.
                val existing = androidx.compose.runtime.remember(id) { user.notes.firstOrNull { it.id == id } }
                NoteScreen(
                    existing = existing,
                    onSave = { vm.saveNote(it) },
                    onDelete = { vm.deleteNote(it) },
                    onClose = { nav.popBackStack() },
                )
            }
            composable(Routes.COLOURS) {
                ColoursScreen(saved = user.colors, onSave = { vm.saveColors(it) })
            }
            composable(Routes.PROFILE_EDIT) {
                EditProfileScreen(
                    config = config,
                    user = user,
                    photo = vm.avatarFile(),
                    onSave = { name, type, emoji, color, argb, text ->
                        vm.saveProfile(name, type, emoji, color, argb, text)
                        nav.popBackStack()
                    },
                    onPhoto = { uri, done -> vm.setPhoto(uri, done) },
                    onRemovePhoto = { vm.removePhoto() },
                )
            }
            composable(Routes.LANGUAGES) {
                LanguagePickerScreen(regions = config.regions, pack = pack, user = user) { lang, variety ->
                    vm.setLanguage(lang, variety)
                    nav.popBackStack()
                }
            }
            composable(
                Routes.LESSON,
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { e ->
                val id = e.arguments?.getString("id").orEmpty()
                androidx.compose.runtime.LaunchedEffect(id) { vm.ensureForId(id) }
                LessonScreen(
                    config = config,
                    pack = pack,
                    user = user,
                    lessonId = id,
                    onOpened = { vm.markOpened(it) },
                    onToggleSave = { vm.toggleSaved(it) },
                    onFeedback = { related -> nav.navigate(Routes.feedback(null, related)) },
                    onPractice = { nav.navigate(Routes.practice(id)) },
                    onComplete = { vm.completeLesson(id) },
                    onOpenLesson = { next ->
                        nav.navigate(Routes.lesson(next)) {
                            popUpTo(Routes.LESSON) { inclusive = true }
                        }
                    },
                )
            }
            composable(
                Routes.PRACTICE,
                arguments = listOf(navArgument("id") { type = NavType.StringType }),
            ) { e ->
                val id = e.arguments?.getString("id").orEmpty()
                androidx.compose.runtime.LaunchedEffect(id) { if (id != Routes.SAVED_PRACTICE_ID) vm.ensureForId(id) }
                val waiting = id != Routes.SAVED_PRACTICE_ID && pack.lesson(id) == null &&
                    pack.codeForId(id).let { it != null && it !in pack.loadedCodes() }
                if (waiting) { LoadingScreen(); return@composable }
                val entries = if (id == Routes.SAVED_PRACTICE_ID) {
                    user.savedEntries.mapNotNull { pack.entry(it) }
                } else {
                    pack.lesson(id)?.entries ?: emptyList()
                }
                PracticeScreen(
                    entries = entries,
                    isSample = pack.isSample,
                    flash = config.features.flashOnCorrect,
                    sentences = config.features.sentenceBuilder,
                    celebrate = user.celebrate,
                    // Finishing a practice round completes the lesson (saved-word review is not a lesson).
                    onFinished = { if (id != Routes.SAVED_PRACTICE_ID && pack.lesson(id) != null) vm.completeLesson(id) },
                )
            }
            composable(
                Routes.FEEDBACK,
                arguments = listOf(
                    navArgument("type") { type = NavType.StringType; nullable = true; defaultValue = null },
                    navArgument("related") { type = NavType.StringType; nullable = true; defaultValue = null },
                ),
            ) { e ->
                androidx.compose.runtime.LaunchedEffect(e.arguments?.getString("related")) { vm.ensureForId(e.arguments?.getString("related")) }
                FeedbackScreen(
                    config = config,
                    pack = pack,
                    user = user,
                    initialType = e.arguments?.getString("type"),
                    relatedId = e.arguments?.getString("related"),
                    onSubmit = { type, related, message, rating, contact, onSaved ->
                        vm.submitFeedback(type, user.languageCode, related, message, rating, contact, onSaved)
                    },
                    onDone = { nav.popBackStack() },
                )
            }
        }
    }
}

@Composable
private fun titleFor(route: String?, entry: NavBackStackEntry?, pack: ContentPack, config: AppConfig): String =
    when (route) {
        Routes.LEARN -> config.displayName
        Routes.EXPLORE -> stringResource(R.string.tab_explore)
        Routes.SAVED -> stringResource(R.string.tab_saved)
        Routes.COMMUNITY -> stringResource(R.string.tab_community)
        Routes.PROFILE -> stringResource(R.string.tab_profile)
        Routes.LANGUAGES -> stringResource(R.string.choose_language)
        Routes.PROFILE_EDIT -> stringResource(R.string.your_profile)
        Routes.COLOURS -> stringResource(R.string.colours)
        Routes.SETTINGS -> stringResource(R.string.settings)
        Routes.NOTE -> stringResource(R.string.note)
        Routes.LESSON -> pack.lesson(entry?.arguments?.getString("id"))?.title ?: stringResource(R.string.lesson)
        Routes.PRACTICE -> stringResource(R.string.practice)
        Routes.FEEDBACK -> stringResource(R.string.send_feedback)
        else -> config.displayName
    }
