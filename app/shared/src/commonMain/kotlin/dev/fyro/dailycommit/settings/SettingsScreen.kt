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
import dev.fyro.dailycommit.resources.Res
import dev.fyro.dailycommit.resources.archive_title
import dev.fyro.dailycommit.resources.auto_lock_description
import dev.fyro.dailycommit.resources.auto_lock_title
import dev.fyro.dailycommit.resources.licenses_title
import dev.fyro.dailycommit.resources.settings_about
import dev.fyro.dailycommit.resources.settings_app_lock_unavailable
import dev.fyro.dailycommit.resources.settings_data
import dev.fyro.dailycommit.resources.settings_export
import dev.fyro.dailycommit.resources.settings_habits
import dev.fyro.dailycommit.resources.settings_import
import dev.fyro.dailycommit.resources.settings_theme
import dev.fyro.dailycommit.resources.settings_theme_system
import dev.fyro.dailycommit.resources.settings_theme_true_black
import dev.fyro.dailycommit.resources.settings_theme_white
import dev.fyro.dailycommit.resources.settings_title
import dev.fyro.dailycommit.resources.settings_version
import dev.fyro.dailycommit.resources.today_title
import dev.fyro.dailycommit.text.UiText
import dev.fyro.dailycommit.text.asString
import dev.fyro.dailycommit.text.load
import dev.fyro.dailycommit.text.plainText
import dev.fyro.dailycommit.text.uiText
import dev.fyro.dailycommit.updates.UpdateUiState
import kotlinx.coroutines.launch
import org.jetbrains.compose.resources.StringResource
import org.jetbrains.compose.resources.getString
import org.jetbrains.compose.resources.stringResource
import kotlin.uuid.Uuid

private val SETTINGS_MAX_WIDTH = 640.dp

private val ThemeChoice.label: StringResource
    get() =
        when (this) {
            ThemeChoice.SYSTEM -> Res.string.settings_theme_system
            ThemeChoice.TRUE_BLACK -> Res.string.settings_theme_true_black
            ThemeChoice.WHITE -> Res.string.settings_theme_white
        }

private val SettingsPage?.title: UiText
    get() =
        when (this) {
            null -> uiText(Res.string.today_title)
            SettingsPage.Main -> uiText(Res.string.settings_title)
            SettingsPage.Archive -> uiText(Res.string.archive_title)
            SettingsPage.AutoLock -> uiText(Res.string.auto_lock_title)
            SettingsPage.Licenses -> uiText(Res.string.licenses_title)
            is SettingsPage.LicenseText -> plainText(license.title)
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
    /** Null hides the section, for platforms that cannot lock the app. */
    privacyActions: PrivacyActions? = null,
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
                snackbarHostState.showSnackbar(browserFailureText(url).load(), duration = SnackbarDuration.Long)
            }
        }
    }

    val tellScreenLockIsMissing: () -> Unit = {
        snackbarHostState.currentSnackbarData?.dismiss()
        scope.launch {
            snackbarHostState.showSnackbar(
                getString(Res.string.settings_app_lock_unavailable),
                duration = SnackbarDuration.Long,
            )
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
                        PageTitle(shown.title.asString())
                        MainSettings(
                            uiState = uiState,
                            appVersion = appVersion,
                            onSelectTheme = onSelectTheme,
                            onOpenPage = onOpenPage,
                            onOpenLink = openLink,
                            dataActions = dataActions,
                            privacySection = {
                                if (privacyActions != null) {
                                    PrivacySection(uiState, privacyActions, tellScreenLockIsMissing, onOpenPage)
                                }
                            },
                            updatesSection = {
                                if (updateActions != null) UpdatesSection(updateState, updateActions, openLink)
                            },
                        )
                    }

                    SettingsPage.Archive -> {
                        ArchivedHabitsPage(
                            title = shown.title.asString(),
                            habits = uiState.archivedHabits,
                            onRestore = onRestoreHabit,
                            onDelete = onDeleteHabit,
                        )
                    }

                    SettingsPage.AutoLock -> {
                        PageTitle(shown.title.asString(), stringResource(Res.string.auto_lock_description))
                        AutoLockChoice(uiState.autoLockDelay, onSelect = { privacyActions?.onSelectAutoLockDelay(it) })
                    }

                    SettingsPage.Licenses -> {
                        PageTitle(shown.title.asString())
                        LicenseList(onOpenLicense = { onOpenPage(SettingsPage.LicenseText(it)) })
                    }

                    is SettingsPage.LicenseText -> {
                        PageTitle(shown.title.asString(), description = stringResource(shown.license.licenseName))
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
                    destination = page.parent.title.asString(),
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
    privacySection: @Composable () -> Unit,
    updatesSection: @Composable () -> Unit,
) {
    SettingsSection(title = stringResource(Res.string.settings_theme)) {
        SegmentedChoice(
            options = ThemeChoice.entries,
            selected = uiState.theme,
            label = { it.label },
            onSelect = onSelectTheme,
            modifier = Modifier.fillMaxWidth(),
        )
    }
    SettingsSection(title = stringResource(Res.string.settings_habits)) {
        SettingsGroup {
            SettingsRow(
                icon = DailyCommitIcons.Archive,
                label = stringResource(Res.string.archive_title),
                value = uiState.archivedHabits.size.toString(),
                onClick = { onOpenPage(SettingsPage.Archive) },
            )
        }
    }
    privacySection()
    if (dataActions != null) {
        SettingsSection(title = stringResource(Res.string.settings_data)) {
            SettingsGroup {
                SettingsRow(
                    icon = DailyCommitIcons.Upload,
                    label = stringResource(Res.string.settings_export),
                    onClick = dataActions.onExport,
                )
                SettingsDivider()
                SettingsRow(
                    icon = DailyCommitIcons.Download,
                    label = stringResource(Res.string.settings_import),
                    onClick = dataActions.onImport,
                )
            }
        }
    }
    updatesSection()
    SettingsSection(title = stringResource(Res.string.settings_about)) {
        SettingsGroup {
            if (appVersion != null) {
                SettingsRow(
                    icon = DailyCommitIcons.Info,
                    label = stringResource(Res.string.settings_version),
                    value = appVersion,
                )
                SettingsDivider()
            }
            for (link in AboutLink.entries) {
                SettingsRow(
                    icon = link.icon,
                    label = stringResource(link.label),
                    value = link.value,
                    action = RowAction.OPEN_BROWSER,
                    onClick = { onOpenLink(link.url) },
                )
                SettingsDivider()
            }
            SettingsRow(
                icon = DailyCommitIcons.FileText,
                label = stringResource(Res.string.licenses_title),
                onClick = { onOpenPage(SettingsPage.Licenses) },
            )
        }
    }
}
