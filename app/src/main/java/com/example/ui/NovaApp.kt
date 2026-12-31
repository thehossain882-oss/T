package com.example.ui

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Home
import androidx.compose.material.icons.outlined.Person
import androidx.compose.material.icons.outlined.Public
import androidx.compose.material.icons.rounded.Home
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.credentials.CredentialManager
import androidx.lifecycle.ViewModelProvider.AndroidViewModelFactory.Companion.APPLICATION_KEY
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import com.example.R
import com.example.auth.authStateFlow
import com.example.auth.signOutSafely
import com.example.core.AppLanguage
import com.example.core.AppPreferences
import com.example.core.LocalNovaStrings
import com.example.core.ThemeMode
import com.example.core.stringsFor
import com.example.data.NoticeItem
import com.example.data.NovaAdminRepository
import com.example.data.NovaRepository
import com.example.data.UiState
import com.example.ui.screens.AboutAppScreen
import com.example.ui.screens.AdminPanelScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.LearningScreen
import com.example.ui.screens.NoticeBoardScreen
import com.example.ui.screens.PdfLibraryScreen
import com.example.ui.screens.ProfileScreen
import com.example.ui.screens.SplashScreen
import com.example.ui.screens.StudyMaterialsScreen
import com.example.ui.screens.VideoClassesScreen
import com.example.ui.theme.NovaTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreSettings
import com.google.firebase.firestore.PersistentCacheSettings
import kotlinx.coroutines.launch

@Composable
fun NovaApp(auth: FirebaseAuth = Firebase.auth) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val preferences = remember(context) { AppPreferences(context.applicationContext) }
    val language by preferences.language.collectAsStateWithLifecycle(initialValue = AppLanguage.BENGALI)
    val themeMode by preferences.themeMode.collectAsStateWithLifecycle(initialValue = ThemeMode.LIGHT)
    var showSplash by rememberSaveable { mutableStateOf(true) }

    val darkTheme = when (themeMode) {
        ThemeMode.SYSTEM -> isSystemInDarkTheme()
        ThemeMode.LIGHT -> false
        ThemeMode.DARK -> true
    }

    val currentUser by auth.authStateFlow().collectAsStateWithLifecycle(initialValue = auth.currentUser)

    NovaTheme(darkTheme = darkTheme) {
        CompositionLocalProvider(LocalNovaStrings provides stringsFor(language)) {
            AnimatedContent(
                targetState = showSplash,
                transitionSpec = { fadeIn(tween(420)) togetherWith fadeOut(tween(420)) },
                label = "splash_transition"
            ) { isSplashing ->
                if (isSplashing) {
                    SplashScreen(onFinished = { showSplash = false })
                } else {
                    val user = currentUser
                    if (user == null) {
                        AuthScreen(
                            language = language,
                            onLanguageChange = { newLang -> scope.launch { preferences.setLanguage(newLang) } },
                            onAuthSuccess = {}
                        )
                    } else {
                        val uid = user.uid
                        key(uid) {
                            val vm: NovaViewModel = viewModel(
                                key = uid,
                                factory = viewModelFactory {
                                    initializer {
                                        val app = checkNotNull(this[APPLICATION_KEY])
                                        val databaseId = app.getString(R.string.firestore_database_id)
                                        val db = FirebaseFirestore.getInstance(databaseId)
                                        // Enable Firestore offline persistence safely
                                        try {
                                            db.firestoreSettings = FirebaseFirestoreSettings.Builder()
                                                .setLocalCacheSettings(PersistentCacheSettings.newBuilder().build())
                                                .build()
                                        } catch (_: IllegalStateException) {
                                            // Already configured for this process
                                        }
                                        val repo = NovaRepository(db, auth)
                                        val adminRepo = NovaAdminRepository(db, auth)
                                        NovaViewModel(repo, adminRepo, AppPreferences(app), uid)
                                    }
                                }
                            )
                            AuthenticatedNovaScaffold(viewModel = vm)
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AuthenticatedNovaScaffold(viewModel: NovaViewModel) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }
    val navController = rememberNavController()
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route ?: "home"
    val strings = LocalNovaStrings.current
    val snackbarHostState = remember { SnackbarHostState() }

    val snackbarMessage by viewModel.snackbarMessage.collectAsStateWithLifecycle()
    val language by viewModel.language.collectAsStateWithLifecycle()
    val themeMode by viewModel.themeMode.collectAsStateWithLifecycle()
    val selectedClassId by viewModel.selectedClassId.collectAsStateWithLifecycle()
    val userProfile by viewModel.userProfile.collectAsStateWithLifecycle()
    val isAdmin by viewModel.isAdmin.collectAsStateWithLifecycle()
    val classes by viewModel.customClasses.collectAsStateWithLifecycle()
    val subjects by viewModel.subjects.collectAsStateWithLifecycle()
    val materialsState by viewModel.materialsState.collectAsStateWithLifecycle()
    val pdfsState by viewModel.pdfsState.collectAsStateWithLifecycle()
    val lessonsState by viewModel.lessonsState.collectAsStateWithLifecycle()
    val videosState by viewModel.videosState.collectAsStateWithLifecycle()
    val noticesState by viewModel.noticesState.collectAsStateWithLifecycle()
    val bookmarks by viewModel.bookmarks.collectAsStateWithLifecycle()
    val progressItems by viewModel.progressItems.collectAsStateWithLifecycle()
    val allUsers by viewModel.allUsersForAdmin.collectAsStateWithLifecycle()
    val selectedStudentProgress by viewModel.selectedStudentProgress.collectAsStateWithLifecycle()

    LaunchedEffect(snackbarMessage) {
        val msg = snackbarMessage ?: return@LaunchedEffect
        snackbarHostState.showSnackbar(msg)
        viewModel.consumeSnackbar()
    }

    val unreadNoticeCount = remember(noticesState, progressItems) {
        val notices = (noticesState as? UiState.Success)?.data ?: return@remember 0
        val readIds = progressItems.filter { it.itemType == "notice" && it.readNotice }.map { it.itemId }.toSet()
        notices.count { it.id !in readIds }
    }

    val latestNotice: NoticeItem? = remember(noticesState) {
        val notices = (noticesState as? UiState.Success)?.data ?: return@remember null
        notices.sortedWith(
            compareByDescending<NoticeItem> { it.important }
                .thenByDescending { it.createdAt?.seconds ?: 0L }
        ).firstOrNull()
    }

    val recentActivity = remember(progressItems) {
        progressItems.sortedByDescending { it.updatedAt?.seconds ?: 0L }
    }

    val showBottomBar = currentRoute in setOf("home", "learning", "profile")
    val safeBack: () -> Unit = {
        if (navController.previousBackStackEntry != null) {
            navController.popBackStack()
        }
    }
    val safeNavigate: (String) -> Unit = { route ->
        if (route in setOf("home", "materials", "pdfs", "learning", "videos", "notices", "search", "profile", "about", "admin")) {
            navController.navigate(route) {
                launchSingleTop = true
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val useRail = maxWidth >= 600.dp

        Scaffold(
            snackbarHost = { SnackbarHost(snackbarHostState) },
            bottomBar = {
                if (showBottomBar && !useRail) {
                    NavigationBar(
                        containerColor = MaterialTheme.colorScheme.surface,
                        windowInsets = WindowInsets.navigationBars
                    ) {
                        NavigationBarItem(
                            selected = currentRoute == "home",
                            onClick = {
                                navController.navigate("home") {
                                    popUpTo("home") { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == "home") Icons.Rounded.Home else Icons.Outlined.Home,
                                    contentDescription = strings.navHome
                                )
                            },
                            label = {
                                Text(
                                    text = strings.navHome,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag("bottom_nav_home")
                        )
                        NavigationBarItem(
                            selected = currentRoute == "learning",
                            onClick = {
                                navController.navigate("learning") {
                                    popUpTo("home")
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == "learning") Icons.Rounded.Public else Icons.Outlined.Public,
                                    contentDescription = strings.navLearning
                                )
                            },
                            label = {
                                Text(
                                    text = strings.navLearning,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag("bottom_nav_learning")
                        )
                        NavigationBarItem(
                            selected = currentRoute == "profile",
                            onClick = {
                                navController.navigate("profile") {
                                    popUpTo("home")
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == "profile") Icons.Rounded.Person else Icons.Outlined.Person,
                                    contentDescription = strings.navProfile
                                )
                            },
                            label = {
                                Text(
                                    text = strings.navProfile,
                                    maxLines = 1,
                                    softWrap = false,
                                    overflow = TextOverflow.Ellipsis
                                )
                            },
                            modifier = Modifier.testTag("bottom_nav_profile")
                        )
                    }
                }
            }
        ) { innerPadding ->
            Row(
                modifier = Modifier
                    .fillMaxSize()
                    .padding(innerPadding)
            ) {
                if (showBottomBar && useRail) {
                    NavigationRail(containerColor = MaterialTheme.colorScheme.surface) {
                        Spacer(modifier = Modifier.weight(1f))
                        NavigationRailItem(
                            selected = currentRoute == "home",
                            onClick = {
                                navController.navigate("home") {
                                    popUpTo("home") { inclusive = true }
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == "home") Icons.Rounded.Home else Icons.Outlined.Home,
                                    contentDescription = strings.navHome
                                )
                            },
                            label = { Text(strings.navHome, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("bottom_nav_home")
                        )
                        NavigationRailItem(
                            selected = currentRoute == "learning",
                            onClick = {
                                navController.navigate("learning") {
                                    popUpTo("home")
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == "learning") Icons.Rounded.Public else Icons.Outlined.Public,
                                    contentDescription = strings.navLearning
                                )
                            },
                            label = { Text(strings.navLearning, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("bottom_nav_learning")
                        )
                        NavigationRailItem(
                            selected = currentRoute == "profile",
                            onClick = {
                                navController.navigate("profile") {
                                    popUpTo("home")
                                    launchSingleTop = true
                                }
                            },
                            icon = {
                                Icon(
                                    imageVector = if (currentRoute == "profile") Icons.Rounded.Person else Icons.Outlined.Person,
                                    contentDescription = strings.navProfile
                                )
                            },
                            label = { Text(strings.navProfile, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                            modifier = Modifier.testTag("bottom_nav_profile")
                        )
                        Spacer(modifier = Modifier.weight(1f))
                    }
                }
                Box(modifier = Modifier.weight(1f).fillMaxSize()) {
                    NavHost(navController = navController, startDestination = "home") {
                composable("home") {
                    HomeScreen(
                        userProfile = userProfile,
                        selectedClassId = selectedClassId,
                        unreadNoticeCount = unreadNoticeCount,
                        latestNotice = latestNotice,
                        recentActivity = recentActivity,
                        onNavigateMaterials = { safeNavigate("materials") },
                        onNavigatePdfLibrary = { safeNavigate("pdfs") },
                        onNavigateLearning = { safeNavigate("learning") },
                        onNavigateVideos = { safeNavigate("videos") },
                        onNavigateNotices = { safeNavigate("notices") },
                        onNavigateProfile = { safeNavigate("profile") },
                        onNavigateSearch = { safeNavigate("search") }
                    )
                }
                composable("materials") {
                    StudyMaterialsScreen(
                        classes = classes,
                        subjects = subjects,
                        materialsState = materialsState,
                        bookmarks = bookmarks,
                        recentProgress = progressItems,
                        onBack = safeBack,
                        onOpenMaterial = { mat ->
                            viewModel.recordOpened(
                                itemId = mat.id,
                                itemType = "material",
                                title = mat.title,
                                subtitle = "${mat.subjectName} • ${mat.chapter}",
                                classId = mat.classId,
                                subjectName = mat.subjectName
                            )
                        },
                        onToggleBookmark = { mat ->
                            viewModel.toggleBookmark(
                                itemId = mat.id,
                                itemType = "material",
                                title = mat.title,
                                subtitle = mat.chapter,
                                classId = mat.classId,
                                subjectName = mat.subjectName
                            )
                        }
                    )
                }
                composable("pdfs") {
                    PdfLibraryScreen(
                        classes = classes,
                        subjects = subjects,
                        pdfsState = pdfsState,
                        bookmarks = bookmarks,
                        recentProgress = progressItems,
                        onBack = safeBack,
                        onOpenPdf = { pdf ->
                            viewModel.recordOpened(
                                itemId = pdf.id,
                                itemType = "pdf",
                                title = pdf.title,
                                subtitle = "${pdf.subjectName} • ${pdf.chapter}",
                                classId = pdf.classId,
                                subjectName = pdf.subjectName
                            )
                        },
                        onToggleBookmark = { pdf ->
                            viewModel.toggleBookmark(
                                itemId = pdf.id,
                                itemType = "pdf",
                                title = pdf.title,
                                subtitle = pdf.chapter,
                                classId = pdf.classId,
                                subjectName = pdf.subjectName
                            )
                        },
                        onMessage = { viewModel.showMessage(it) }
                    )
                }
                composable("learning") {
                    LearningScreen(
                        classes = classes,
                        subjects = subjects,
                        lessonsState = lessonsState,
                        bookmarks = bookmarks,
                        progressItems = progressItems,
                        showBackButton = navController.previousBackStackEntry != null,
                        onBack = safeBack,
                        onMarkLessonOpened = { lesson, completed ->
                            viewModel.recordOpened(
                                itemId = lesson.id,
                                itemType = "lesson",
                                title = lesson.topicTitle,
                                subtitle = "${lesson.subjectName} • ${lesson.chapter}",
                                classId = lesson.classId,
                                subjectName = lesson.subjectName,
                                completed = completed
                            )
                        },
                        onQuizCompleted = { lesson, score, total ->
                            viewModel.recordQuizScore(lesson, score, total)
                        },
                        onToggleBookmark = { lesson ->
                            viewModel.toggleBookmark(
                                itemId = lesson.id,
                                itemType = "lesson",
                                title = lesson.topicTitle,
                                subtitle = lesson.chapter,
                                classId = lesson.classId,
                                subjectName = lesson.subjectName
                            )
                        }
                    )
                }
                composable("videos") {
                    VideoClassesScreen(
                        classes = classes,
                        subjects = subjects,
                        videosState = videosState,
                        bookmarks = bookmarks,
                        recentProgress = progressItems,
                        onBack = safeBack,
                        onWatchVideo = { vid ->
                            viewModel.recordOpened(
                                itemId = vid.id,
                                itemType = "video",
                                title = vid.title,
                                subtitle = "${vid.subjectName} • ${vid.chapter}",
                                classId = vid.classId,
                                subjectName = vid.subjectName
                            )
                        },
                        onToggleBookmark = { vid ->
                            viewModel.toggleBookmark(
                                itemId = vid.id,
                                itemType = "video",
                                title = vid.title,
                                subtitle = vid.chapter,
                                classId = vid.classId,
                                subjectName = vid.subjectName
                            )
                        }
                    )
                }
                composable("notices") {
                    NoticeBoardScreen(
                        noticesState = noticesState,
                        progressItems = progressItems,
                        onBack = safeBack,
                        onMarkNoticeRead = { notice ->
                            viewModel.recordOpened(
                                itemId = notice.id,
                                itemType = "notice",
                                title = notice.title,
                                subtitle = notice.publishedDateLabel,
                                readNotice = true
                            )
                        }
                    )
                }
                composable("search") {
                    GlobalSearchScreen(
                        classes = classes,
                        materialsState = materialsState,
                        pdfsState = pdfsState,
                        lessonsState = lessonsState,
                        videosState = videosState,
                        noticesState = noticesState,
                        onBack = safeBack,
                        onNavigateRoute = safeNavigate
                    )
                }
                composable("profile") {
                    ProfileScreen(
                        userProfile = userProfile,
                        classes = classes,
                        isAdmin = isAdmin,
                        language = language,
                        themeMode = themeMode,
                        bookmarks = bookmarks,
                        progressItems = progressItems,
                        onLanguageChange = viewModel::setLanguage,
                        onThemeChange = viewModel::setThemeMode,
                        onUpdateProfile = viewModel::updateProfile,
                        onOpenAdminPanel = { safeNavigate("admin") },
                        onOpenAboutApp = { safeNavigate("about") },
                        onNavigateRoute = safeNavigate,
                        onSignOut = {
                            viewModel.prepareForSignOut()
                            signOutSafely(credentialManager, scope)
                        }
                    )
                }
                composable("about") {
                    AboutAppScreen(onBack = safeBack)
                }
                composable("admin") {
                    AdminPanelScreen(
                        isAdmin = isAdmin,
                        classes = classes,
                        subjects = subjects,
                        materialsState = materialsState,
                        pdfsState = pdfsState,
                        lessonsState = lessonsState,
                        videosState = videosState,
                        noticesState = noticesState,
                        allUsers = allUsers,
                        selectedStudentProgress = selectedStudentProgress,
                        viewModel = viewModel,
                        onBack = safeBack
                    )
                }
                    }
                }
            }
        }
    }
}
