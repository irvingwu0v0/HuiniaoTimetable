package com.irvingwu.huiniaotable.ui

import android.widget.Toast
import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.irvingwu.huiniaotable.R
import com.irvingwu.huiniaotable.data.AppState
import com.irvingwu.huiniaotable.t
import com.irvingwu.huiniaotable.ui.components.HuiniaoPageList
import com.irvingwu.huiniaotable.ui.components.HuiniaoPageScaffold
import com.irvingwu.huiniaotable.ui.components.HuiniaoTopBarStyle
import com.irvingwu.huiniaotable.ui.icons.AppIcons
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.CardListGroupScope
import io.github.suqi8.coui.kmp.basic.Surface
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.preference.SwitchPreference
import io.github.suqi8.coui.kmp.theme.COUITheme
import com.irvingwu.huiniaotable.ui.timetable.ConfirmDialog
import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/** 连点应用图标解锁开发者调试模式的次数。 */
private const val DEBUG_UNLOCK_TAPS = 10

private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

/** 「设置」页：COUI 17  PreferenceCategory + CardListGroup 结构。 */
@Composable
fun SettingsContent(
    state: AppState,
    onImport: () -> Unit,
    onSyncCalendar: () -> Unit,
    onSetTermStart: (LocalDate) -> Unit,
    onOpenAppearance: () -> Unit,
    onOpenTimetables: () -> Unit,
    onExportBackup: () -> Unit,
    onRestoreBackup: () -> Unit,
    onClassNotify: (Boolean) -> Unit,
    onOpenDebug: () -> Unit,
    onClearTimetable: () -> Unit,
    onOpenClassTimes: () -> Unit = {},
    onOpenHolidays: () -> Unit = {},
    onSyncNow: () -> Unit = {},
    onAutoSync: (Boolean) -> Unit = {},
    onSignOut: () -> Unit = {},
) {
    val context = LocalContext.current
    val versionName = remember {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }
            .getOrNull() ?: "2.0"
    }

    var showStartPicker by remember { mutableStateOf(false) }
    var confirmClear by remember { mutableStateOf(false) }
    var logoTaps by rememberSaveable { mutableIntStateOf(0) }

    HuiniaoPageScaffold(
        title = t("设置", "Settings"),
        subtitle = "v$versionName",
        topBarStyle = HuiniaoTopBarStyle.Large,
        overlayContent = {
            if (showStartPicker) {
                PickDateDialog(
                    title = t("选取开学首周周一日期", "Select the first Monday of term"),
                    current = state.termStart,
                    onDismiss = { showStartPicker = false },
                    onConfirm = {
                        onSetTermStart(it)
                        showStartPicker = false
                    },
                )
            }
            if (confirmClear) {
                ConfirmDialog(
                    show = true,
                    title = t("清空当前课表？", "Clear this timetable?"),
                    message = t("当前课表的全部课程和调课记录将被清除，可在课表页撤销。", "All classes and moves in this timetable will be removed. You can undo this on the timetable page."),
                    confirm = t("清除", "Clear"),
                    onConfirm = { confirmClear = false; onClearTimetable() },
                    onDismiss = { confirmClear = false },
                )
            }
        },
    ) { scope ->
        HuiniaoPageList(scope = scope, modifier = Modifier.testTag("settings_list")) {
            settingsGroup("semester", t("学期与课表", "Semester")) {
                item(key = "timetables") {
                    ArrowPreference(
                        title = t("我的课表", "Timetables"),
                        summary = t(
                            "${state.timetable?.name.orEmpty()}、共 ${state.library.timetables.size} 张",
                            "${state.timetable?.name.orEmpty()}, ${state.library.timetables.size} total",
                        ),
                        startAction = { PreferenceIcon(AppIcons.Week) },
                        onClick = onOpenTimetables,
                    )
                }
                item(key = "import") {
                    ArrowPreference(
                        title = t("导入课表", "Import timetable"),
                        summary = state.schedule?.let {
                            t("最近导入：${formatTime(it.fetchedAt)}", "Last import: ${formatTime(it.fetchedAt)}")
                        },
                        startAction = { PreferenceIcon(AppIcons.FileUpload) },
                        onClick = onImport,
                    )
                }
                item(key = "term_start") {
                    ArrowPreference(
                        title = t("开学日期", "Term start"),
                        summary = state.termStart?.format(dateFormatter) ?: t("未设置", "Not set"),
                        startAction = { PreferenceIcon(AppIcons.CalendarMonth) },
                        onClick = { showStartPicker = true },
                    )
                }
                item(key = "periods") {
                    ArrowPreference(
                        title = t("作息时间", "Period times"),
                        summary = state.timeTable.label,
                        startAction = { PreferenceIcon(AppIcons.Schedule) },
                        onClick = onOpenClassTimes,
                    )
                }
                item(key = "holidays") {
                    ArrowPreference(
                        title = t("节假日与调休", "Holidays & makeup days"),
                        summary = state.weekendMode.label,
                        startAction = { PreferenceIcon(AppIcons.HolidayVillage) },
                        onClick = onOpenHolidays,
                    )
                }
            }
            settingsGroup("sync", t("教务同步", "Portal sync")) {
                val sync = state.sync
                item(key = "auto_sync") {
                    SwitchPreference(
                        checked = sync.autoSync,
                        onCheckedChange = onAutoSync,
                        title = t("打开 App 时自动同步", "Sync when the app opens"),
                        summary = t(
                            "用保存的教务登录在后台更新课表，失败不会改动本地课表",
                            "Updates the timetable in the background with the saved sign-in; failures never change local data",
                        ),
                        startAction = { PreferenceIcon(AppIcons.Sync) },
                    )
                }
                item(key = "sync_now") {
                    ArrowPreference(
                        title = t("立即同步", "Sync now"),
                        summary = when {
                            sync.running -> t("正在同步…", "Syncing…")
                            sync.error != null -> sync.error
                            !sync.connected -> t("从教务网页导入一次课表后即可同步", "Import from the school portal once to enable sync")
                            else -> t("上次同步：${formatTime(sync.lastSyncAt)}", "Last sync: ${formatTime(sync.lastSyncAt)}")
                        },
                        startAction = { PreferenceIcon(AppIcons.Refresh) },
                        onClick = if (sync.running) null else if (sync.connected) onSyncNow else onImport,
                    )
                }
                if (sync.connected) item(key = "sign_out") {
                    ArrowPreference(
                        title = t("退出教务登录", "Sign out of portal"),
                        summary = t("删除本机保存的 ${sync.host} 登录状态", "Remove the saved sign-in for ${sync.host}"),
                        startAction = { PreferenceIcon(AppIcons.Login) },
                        onClick = onSignOut,
                    )
                }
            }
            settingsGroup("appearance", t("显示", "Appearance")) {
                item(key = "appearance") {
                    ArrowPreference(
                        title = t("外观与显示", "Appearance"),
                        summary = listOf(state.ui.themeMode.label, state.ui.density.label, state.ui.cardStyle.label).joinToString(t("、", ", ")),
                        startAction = { PreferenceIcon(AppIcons.Palette) },
                        onClick = onOpenAppearance,
                    )
                }
            }
            settingsGroup("reminders", t("提醒与日历", "Reminders & calendar")) {
                item(key = "notify") {
                    SwitchPreference(
                        checked = state.classNotify,
                        onCheckedChange = onClassNotify,
                        title = t("上课提醒", "Class reminders"),
                        summary = t("提前 15 分钟提醒", "15 minutes before class"),
                        startAction = { PreferenceIcon(AppIcons.NotificationsActive) },
                    )
                }
                if (state.timetable?.courses?.isNotEmpty() == true) item(key = "calendar") {
                    ArrowPreference(
                        title = t("同步到系统日历", "Sync to calendar"),
                        summary = t("将本学期课程写入日历", "Add this term's classes to the calendar"),
                        startAction = { PreferenceIcon(AppIcons.CalendarMonth) },
                        onClick = onSyncCalendar,
                    )
                }
            }
            settingsGroup("data", t("数据", "Data")) {
                item(key = "export") {
                    ArrowPreference(
                        title = t("导出备份", "Export backup"),
                        summary = t("全部课表、调课记录与外观设置，保存为 JSON 文件", "All timetables, moves and appearance settings as a JSON file"),
                        startAction = { PreferenceIcon(AppIcons.Backup) },
                        onClick = onExportBackup,
                    )
                }
                item(key = "restore") {
                    ArrowPreference(
                        title = t("从备份恢复", "Restore from backup"),
                        summary = t("会替换本机全部课表", "Replaces all timetables on this device"),
                        startAction = { PreferenceIcon(AppIcons.Restore) },
                        onClick = onRestoreBackup,
                    )
                }
                if (state.timetable?.courses?.isNotEmpty() == true) item(key = "clear") {
                    ArrowPreference(
                        title = t("清空当前课表", "Clear this timetable"),
                        startAction = { PreferenceIcon(AppIcons.DeleteSweep) },
                        onClick = { confirmClear = true },
                    )
                }
            }
            settingsGroup("about", t("关于", "About")) {
                item(key = "app") {
                    BasicComponent(
                        startAction = {
                            Surface(
                                shape = CircleShape,
                                color = COUITheme.colorScheme.cardPressed,
                                modifier = Modifier.size(54.dp),
                            ) {
                                Image(
                                    painter = painterResource(R.drawable.ic_app_logo),
                                    contentDescription = t("应用图标", "App icon"),
                                    modifier = Modifier.padding(6.dp).fillMaxSize(),
                                    contentScale = ContentScale.Fit,
                                )
                            }
                        },
                        endActions = {},
                        onClick = {
                            logoTaps += 1
                            val remaining = DEBUG_UNLOCK_TAPS - logoTaps
                            when {
                                remaining <= 0 -> {
                                    logoTaps = 0
                                    Toast.makeText(context, t("已进入开发者调试模式", "Developer mode enabled"), Toast.LENGTH_SHORT).show()
                                    onOpenDebug()
                                }
                                remaining <= 5 -> Toast.makeText(
                                    context,
                                    t("再点击 $remaining 次进入开发者调试模式", "$remaining more taps to enable developer mode"),
                                    Toast.LENGTH_SHORT,
                                ).show()
                            }
                        },
                    ) {
                        Text(stringResource(R.string.app_name), fontWeight = FontWeight.SemiBold)
                        Text(
                            t("版本 $versionName", "Version $versionName"),
                            style = COUITheme.textStyles.bodyS,
                            color = COUITheme.colorScheme.labelSecondary,
                        )
                    }
                }
                item(key = "privacy") {
                    BasicComponent(
                        startAction = { PreferenceIcon(AppIcons.Shield) },
                        title = t("隐私", "Privacy"),
                        summary = t(
                            "课表在本机解析，不保存学号或密码；教务登录 Cookie 仅用系统密钥库加密保存在本机。",
                            "Timetables are read locally. The app never stores your student ID or password; the portal sign-in cookie is kept on this device, encrypted with the system keystore.",
                        ),
                    )
                }
            }
        }
    }
}

private fun LazyListScope.settingsGroup(
    key: String,
    title: String,
    rows: CardListGroupScope.() -> Unit,
) {
    item(key = key) {
        PreferenceCategory(title = title)
        Card(modifier = Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            CardListGroup { rows() }
        }
    }
}

private fun formatTime(epochMillis: Long): String {
    if (epochMillis <= 0L) return t("尚未执行同步", "Never synced")
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(timeFormatter)
}
