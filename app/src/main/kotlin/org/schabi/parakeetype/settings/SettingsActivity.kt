package org.schabi.parakeetype.settings

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.layout.padding
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.*
import androidx.compose.foundation.layout.*
import androidx.compose.ui.Alignment
import androidx.compose.ui.unit.dp
import org.schabi.parakeetype.settings.model.Bundled
import org.schabi.parakeetype.settings.preferences.AppPreferences
import kotlinx.coroutines.flow.first
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.tooling.preview.Preview
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.currentBackStackEntryAsState
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navDeepLink
import org.schabi.parakeetype.BuildConfig
import org.schabi.parakeetype.R
import org.schabi.parakeetype.audio.PermissionHelper
import org.schabi.parakeetype.crash.CrashReportDialog
import org.schabi.parakeetype.crash.CrashReporter
import org.schabi.parakeetype.inference.InferenceService
import org.schabi.parakeetype.settings.model.ModelStorageManager
import org.schabi.parakeetype.settings.screens.HomeMenu
import org.schabi.parakeetype.settings.screens.HomeScreen
import org.schabi.parakeetype.settings.screens.InputPreferencesScreen
import org.schabi.parakeetype.settings.screens.MicCalibrationScreen
import org.schabi.parakeetype.settings.screens.ModelScreen
import org.schabi.parakeetype.settings.screens.ReplacementsMenu
import org.schabi.parakeetype.settings.screens.ReplacementsScreen
import org.schabi.parakeetype.settings.screens.SpeechPreferencesScreen
import org.schabi.parakeetype.settings.screens.ToolsPreferencesScreen
import org.schabi.parakeetype.ui.theme.ParakeetypeTheme

/** Entry-point for the Parakeetype companion / settings app (the launcher icon). */
class SettingsActivity : ComponentActivity() {

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        enableEdgeToEdge()
        setContent {
            ParakeetypeTheme {
                var ready by remember { mutableStateOf(ModelStorageManager.isModelReady(this)) }
                var fraction by remember { mutableFloatStateOf(0f) }
                var failure by remember { mutableStateOf(false) }
                var attempt by remember { mutableIntStateOf(0) }
                LaunchedEffect(attempt) {
                    try {
                        Bundled.install(applicationContext) { fraction = it }
                        ready = true
                    } catch (e: kotlinx.coroutines.CancellationException) { throw e }
                    catch (e: Exception) {
                        android.util.Log.e("Pack", "Preparing offline models", e)
                        failure = true
                    }
                    if (ready && PermissionHelper.hasRecordPermission(this@SettingsActivity)
                        && AppPreferences(applicationContext).keepModelLoaded.first())
                        InferenceService.startKeepLoaded(this@SettingsActivity)
                }
                if (!ready) {
                    Surface(Modifier.fillMaxSize()) {
                        Column(Modifier.fillMaxSize().systemBarsPadding().padding(32.dp),
                            verticalArrangement = Arrangement.Center,
                            horizontalAlignment = Alignment.Start) {
                            Text(stringResource(R.string.app_name), style = MaterialTheme.typography.headlineMedium)
                            Spacer(Modifier.height(16.dp))
                            Text(stringResource(if (failure) R.string.dual_install_failed else R.string.dual_preparing))
                            Spacer(Modifier.height(20.dp))
                            if (failure) Button(onClick = { fraction=0f; failure=false; attempt++ }) {
                                Text(stringResource(R.string.dual_retry))
                            } else LinearProgressIndicator(progress = { fraction }, modifier = Modifier.fillMaxWidth())
                        }
                    }
                    return@ParakeetypeTheme
                }
                val navController = rememberNavController()
                SettingsNavHost(navController = navController)
                val hasCrashReport by CrashReporter.hasPendingReport.collectAsState()
                if (hasCrashReport) CrashReportDialog()
            }
        }
    }
}

object SettingsRoutes {
    const val HOME = "home"
    const val MODEL = "model"
    const val PREF_INPUT = "pref_input"
    const val PREF_SPEECH = "pref_speech"
    const val PREF_TOOLS = "pref_tools"
    const val REPLACEMENTS = "replacements"
    const val CALIBRATION = "calibration"
}

private const val SCREEN_FADE_MS = 300

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun SettingsNavHost(navController: NavHostController) {
    val backStackEntry by navController.currentBackStackEntryAsState()
    val currentRoute = backStackEntry?.destination?.route

    val title = when (currentRoute) {
        SettingsRoutes.HOME -> stringResource(R.string.app_name)
        SettingsRoutes.MODEL -> stringResource(R.string.nav_title_model)
        SettingsRoutes.PREF_INPUT -> stringResource(R.string.nav_title_input)
        SettingsRoutes.PREF_SPEECH -> stringResource(R.string.nav_title_speech)
        SettingsRoutes.PREF_TOOLS -> stringResource(R.string.nav_title_tools)
        SettingsRoutes.REPLACEMENTS -> stringResource(R.string.nav_title_replacements)
        SettingsRoutes.CALIBRATION -> stringResource(R.string.pref_mic_calibrate)
        else -> stringResource(R.string.app_name)
    }

    // Large title that collapses on scroll, as in the Settings app. A fresh state per page,
    // so a page doesn't open with the title collapsed by the previous one.
    val topBarState = remember(currentRoute) { TopAppBarState(-Float.MAX_VALUE, 0f, 0f) }
    val scrollBehavior = TopAppBarDefaults.exitUntilCollapsedScrollBehavior(topBarState)
    // Every page is drawn like a Settings-app sub page on surfaceContainer, and so is its bar.
    val barColor = MaterialTheme.colorScheme.surfaceContainer

    Scaffold(
        modifier = Modifier.nestedScroll(scrollBehavior.nestedScrollConnection),
        containerColor = barColor,
        topBar = {
            LargeTopAppBar(
                title = { Text(title) },
                scrollBehavior = scrollBehavior,
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = barColor,
                    scrolledContainerColor = barColor,
                ),
                navigationIcon = {
                    if (currentRoute != SettingsRoutes.HOME) {
                        IconButton(onClick = { navController.popBackStack() }) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                                contentDescription = stringResource(R.string.cd_back),
                            )
                        }
                    }
                },
                actions = {
                    // Same back-stack entry, so it shares the screen's PreferencesViewModel.
                    val entry = backStackEntry
                    if (entry != null) when (currentRoute) {
                        SettingsRoutes.HOME -> HomeMenu(viewModel = viewModel(viewModelStoreOwner = entry))
                        SettingsRoutes.REPLACEMENTS -> ReplacementsMenu(viewModel = viewModel(viewModelStoreOwner = entry))
                    }
                },
            )
        },
    ) { padding ->
        NavHost(
            navController = navController,
            startDestination = SettingsRoutes.HOME,
            modifier = Modifier.padding(padding),
            // Fade only. The library's default for the predictive back gesture scales the
            // leaving screen down, which looked inconsistent next to the fades elsewhere.
            enterTransition = { fadeIn(tween(SCREEN_FADE_MS)) },
            exitTransition = { fadeOut(tween(SCREEN_FADE_MS)) },
            popEnterTransition = { fadeIn(tween(SCREEN_FADE_MS)) },
            popExitTransition = { fadeOut(tween(SCREEN_FADE_MS)) },
            predictivePopEnterTransition = { fadeIn(tween(SCREEN_FADE_MS)) },
            predictivePopExitTransition = { fadeOut(tween(SCREEN_FADE_MS)) },
        ) {
            composable(
                route = SettingsRoutes.HOME,
                // Handle deep-links from the keyboard (e.g. "Open Parakeetype" buttons)
                deepLinks = listOf(
                    navDeepLink { uriPattern = "parakeetype://settings/home" },
                    navDeepLink { uriPattern = "parakeetype://settings/permissions" },
                ),
            ) {
                HomeScreen(
                    onNavigateToModel = { navController.navigate(SettingsRoutes.MODEL) },
                    onNavigateToInput = { navController.navigate(SettingsRoutes.PREF_INPUT) },
                    onNavigateToSpeech = { navController.navigate(SettingsRoutes.PREF_SPEECH) },
                    onNavigateToTools = { navController.navigate(SettingsRoutes.PREF_TOOLS) },
                    onNavigateToReplacements = { navController.navigate(SettingsRoutes.REPLACEMENTS) },
                )
            }
            composable(
                route = SettingsRoutes.MODEL,
                deepLinks = listOf(
                    navDeepLink { uriPattern = "parakeetype://settings/model" },
                ),
            ) {
                ModelScreen()
            }
            composable(route = SettingsRoutes.PREF_INPUT) {
                InputPreferencesScreen(
                    onNavigateToCalibration = { navController.navigate(SettingsRoutes.CALIBRATION) },
                )
            }
            composable(route = SettingsRoutes.PREF_SPEECH) {
                SpeechPreferencesScreen()
            }
            composable(route = SettingsRoutes.PREF_TOOLS) {
                ToolsPreferencesScreen()
            }
            composable(route = SettingsRoutes.REPLACEMENTS) {
                ReplacementsScreen()
            }
            composable(route = SettingsRoutes.CALIBRATION) {
                MicCalibrationScreen()
            }
        }
    }
}

/** Shows the Home screen inside the full nav scaffold (top bar + nav structure). */
@Preview(showBackground = true, name = "Settings · Home")
@Composable
private fun SettingsNavHostPreview() {
    ParakeetypeTheme {
        SettingsNavHost(navController = rememberNavController())
    }
}

