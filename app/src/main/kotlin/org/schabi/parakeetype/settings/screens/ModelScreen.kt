package org.schabi.parakeetype.settings.screens

import androidx.compose.runtime.*
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import kotlinx.coroutines.launch
import org.schabi.parakeetype.R
import org.schabi.parakeetype.settings.preferences.AppPreferences

@Composable
internal fun modelChoices() = listOf(
    "auto" to stringResource(R.string.dual_auto),
    "keyboard" to stringResource(R.string.dual_follow),
    "sv" to stringResource(R.string.dual_sv),
    "en" to stringResource(R.string.dual_en)
)

@Composable
fun ModelScreen() {
    val context = LocalContext.current
    val prefs = remember(context) { AppPreferences(context.applicationContext) }
    val scope = rememberCoroutineScope()
    val lang by prefs.forcedLanguage.collectAsState(initial = null)
    val config by prefs.dualConfig.collectAsState(initial = 0 to 2)
    val both by prefs.keepBoth.collectAsState(initial = false)
    SettingsColumn {
        GroupSpacer()
        SettingsGroup(listOf(
            { shape -> ChoiceItem(
                stringResource(R.string.dual_title), stringResource(R.string.dual_sub),
                modelChoices(), lang ?: "auto", { scope.launch { prefs.setForcedLanguage(it) } }, shape)
            }
        ))
        SectionHeader(stringResource(R.string.dual_memory))
        PageText(stringResource(R.string.dual_memory_hint))
        SettingsGroup(listOf(
            { shape -> SwitchItem(
                title = stringResource(R.string.dual_both),
                subtitle = stringResource(R.string.dual_ram),
                checked = both,
                enabled = config.first != 0,
                onCheckedChange = { scope.launch { prefs.setKeepBoth(it) } },
                shape = shape
            ) },
            { shape -> ChoiceItem(
                stringResource(R.string.dual_threads), stringResource(R.string.dual_threads_hint),
                listOf("1" to "1", "2" to "2", "3" to "3", "4" to "4"),
                config.second.toString(), { scope.launch { prefs.setWorkers(it) } }, shape)
            }
        ))
        PageText(stringResource(R.string.dual_credit))
    }
}
