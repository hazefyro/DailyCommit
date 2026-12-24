package dev.fyro.dailycommit.settings

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawingPadding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SnackbarDuration
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalUriHandler
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.unit.dp
import dev.fyro.dailycommit.DailyCommitTheme
import dev.fyro.dailycommit.DailyCommitTokens
import dev.fyro.dailycommit.components.AnimatedScreens
import dev.fyro.dailycommit.components.AppSnackbarHost
import dev.fyro.dailycommit.components.BackButton
import dev.fyro.dailycommit.components.DailyCommitIcons
import dev.fyro.dailycommit.form.SegmentedChoice
import dev.fyro.dailycommit.updates.UpdateUiState
import kotlinx.coroutines.launch
import kotlin.uuid.Uuid

private val SETTINGS_MAX_WIDTH = 640.dp

private val ThemeChoice.label: String
    get() =
        when (this) {
            ThemeChoice.SYSTEM -> "System"
            ThemeChoice.TRUE_BLACK -> "True Black"
            ThemeChoice.WHITE -> "White"
        }

private val SettingsPage?.title: String
    get() =
        when (this) {
            null -> "Today"
            SettingsPage.Main -> "Settings"
            SettingsPage.Archive -> "Archived habits"
            SettingsPage.Licenses -> "Licenses"
            is SettingsPage.LicenseText -> license.title
        }

@Composable
fun SettingsScreen(
    page: SettingsPage,
    uiState: SettingsUiState,
    /** Null hides the version. */
    appVersion: String?,
    onBack: () -> Unit,
    onOpenPage: (SettingsPage) -> Unit,
    onSelectTheme: (ThemeChoice) -> Unit,
    onRestoreHabit: (Uuid) -> Unit,
    onDeleteHabit: (Uuid) -> Unit,
    modifier: Modifier = Modifier,
    /** Null hides the section, for platforms without a file picker. */
    dataActions: DataActions? = null,
    backupState: BackupUiState = BackupUiState(),
    /** Null hides the section, for platforms that get updates another way. */
    updateActions: UpdateActions? = null,
    updateState: UpdateUiState = UpdateUiState(),
) {
    val snackbarHostState = remember { SnackbarHostState() }
    val scope = rememberCoroutineScope()
    val uriHandler = LocalUriHandler.current
    val openLink = { url: String ->
        if (!uriHandler.tryOpen(url)) {
            snackbarHostState.currentSnackbarData?.dismiss()
            scope.launch {
                snackbarHostState.showSnackbar(browserFailureMessage(url), duration = SnackbarDuration.Long)
            }
        }
    }

    Box(modifier = modifier.fillMaxSize()) {
        AnimatedScreens(
            screen = page,
            previous = page.parent,
            depth = { generateSequence(it.parent) { parent -> parent.parent }.count() },
            onBack = onBack,
        ) { shown ->
            SettingsPageFrame(page = shown, onBack = onBack) {
                when (shown) {
                    SettingsPage.Main -> {
                        PageTitle(shown.title)
                        MainSettings(uiState, appVersion, onSelectTheme, onOpenPage, openLink, dataActions) {
                            if (updateActions != null) UpdatesSection(updateState, updateActions, openLink)
                        }
                    }

                    SettingsPage.Archive -> {
                        ArchivedHabitsPage(
                            title = shown.title,
                            habits = uiState.archivedHabits,
                            onRestore = onRestoreHabit,
                            onDelete = onDeleteHabit,
                        )
                    }

                    SettingsPage.Licenses -> {
                        PageTitle(shown.title)
                        LicenseList(onOpenLicense = { onOpenPage(SettingsPage.LicenseText(it)) })
                    }

                    is SettingsPage.LicenseText -> {
                        PageTitle(shown.title, description = shown.license.licenseName)
                        LicenseTextContent(shown.license)
                    }
                }
            }
        }
        AppSnackbarHost(
            hostState = snackbarHostState,
            modifier = Modifier.align(Alignment.BottomCenter).safeDrawingPadding(),
        )
    }

    if (dataActions != null) {
        BackupFeedback(backupState, dataActions, snackbarHostState)
    }
    if (updateActions != null) {
        UpdateFeedback(updateState, updateActions, snackbarHostState)
    }
}

@Composable
private fun SettingsPageFrame(
    page: SettingsPage,
    onBack: () -> Unit,
    content: @Composable () -> Unit,
) {
    Surface(
        modifier = Modifier.fillMaxSize(),
        color = MaterialTheme.colorScheme.surface,
    ) {
        Box(
            modifier = Modifier.fillMaxSize().safeDrawingPadding(),
            contentAlignment = Alignment.TopCenter,
        ) {
            Column(
                modifier =
                    Modifier
                        .widthIn(max = SETTINGS_MAX_WIDTH)
                        .fillMaxSize()
                        .padding(horizontal = DailyCommitTokens.Layout.pageInset),
            ) {
                BackButton(
                    destination = page.parent.title,
                    onClick = onBack,
                    modifier = Modifier.padding(top = if (DailyCommitTheme.isWide) 20.dp else 12.dp, bottom = 8.dp),
                )
                Column(
                    modifier =
                        Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .verticalScroll(rememberScrollState())
                            .padding(top = 16.dp, bottom = 28.dp),
                    verticalArrangement = Arrangement.spacedBy(24.dp),
                ) {
                    content()
                }
            }
        }
    }
}

@Composable
internal fun PageTitle(
    title: String,
    description: String? = null,
) {
    Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(
            text = title,
            style =
                if (DailyCommitTheme.isWide) {
                    DailyCommitTheme.typography.pageTitleWide
                } else {
                    DailyCommitTheme.typography.pageTitle
                },
            color = MaterialTheme.colorScheme.onSurface,
            modifier = Modifier.semantics { heading() },
        )
        if (description != null) {
            Text(
                text = description,
                style = DailyCommitTheme.typography.body,
                color = MaterialTheme.colorScheme.onSurfaceVariant,
            )
        }
    }
}

@Composable
private fun MainSettings(
    uiState: SettingsUiState,
    appVersion: String?,
    onSelectTheme: (ThemeChoice) -> Unit,
    onOpenPage: (SettingsPage) -> Unit,
    onOpenLink: (String) -> Unit,
    dataActions: DataActions?,
    updatesSection: @Composable () -> Unit,
) {
    SettingsSection(title = "Theme") {
        SegmentedChoice(
            options = ThemeChoice.entries,
            selected = uiState.theme,
            label = { it.label },
            onSelect = onSelectTheme,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    SettingsSection(title = "Habits") {
        SettingsGroup {
            SettingsRow(
                icon = DailyCommitIcons.Archive,
                label = "Archived habits",
                value = uiState.archivedHabits.size.toString(),
                onClick = { onOpenPage(SettingsPage.Archive) },
            )
        }
    }
    if (dataActions != null) {
        SettingsSection(title = "Data") {
            SettingsGroup {
                SettingsRow(icon = DailyCommitIcons.Upload, label = "Export data", onClick = dataActions.onExport)
                SettingsDivider()
                SettingsRow(icon = DailyCommitIcons.Download, label = "Import data", onClick = dataActions.onImport)
            }
        }
    }
    updatesSection()
    SettingsSection(title = "About") {
        SettingsGroup {
            if (appVersion != null) {
                SettingsRow(icon = DailyCommitIcons.Info, label = "Version", value = appVersion)
                SettingsDivider()
            }
            for (link in AboutLink.entries) {
                SettingsRow(
                    icon = link.icon,
                    label = link.label,
                    value = link.value,
                    action = RowAction.OPEN_BROWSER,
                    onClick = { onOpenLink(link.url) },
                )
                SettingsDivider()
            }
            SettingsRow(
                icon = DailyCommitIcons.FileText,
                label = "Licenses",
                onClick = { onOpenPage(SettingsPage.Licenses) },
            )
        }
    }
}
