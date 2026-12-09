package com.irvingwu.huiniaotable.ui

import android.Manifest
import android.os.Build
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import com.irvingwu.huiniaotable.data.AppState
import com.irvingwu.huiniaotable.data.TimetableRepository
import com.irvingwu.huiniaotable.notify.ClassNotifier
import com.irvingwu.huiniaotable.t
import com.irvingwu.huiniaotable.ui.components.HuiniaoPageList
import com.irvingwu.huiniaotable.ui.components.HuiniaoPageScaffold
import com.irvingwu.huiniaotable.ui.components.HuiniaoTopBarStyle
import com.irvingwu.huiniaotable.ui.icons.AppIcons
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.Button
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.CardListGroupScope
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.SnackbarHostState
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.theme.COUITheme
import kotlinx.coroutines.launch
import java.time.Instant
import java.time.ZoneId
import java.time.format.DateTimeFormatter

/**
 * 开发者调试界面：连点设置页应用图标 10 次进入。
 *
 * 目前提供上课实时通知（Live Updates）的即时预览能力：无需等到真实的上课时间，
 * 即可立刻看到「课前 15 分钟提醒」与「正在上课实时进度」两条通知的真实呈现。
 */
@Composable
fun DebugScreen(
    state: AppState,
    onBack: () -> Unit,
) {
    val context = LocalContext.current
    val snackbarHostState = remember { SnackbarHostState() }
    val coroutineScope = rememberCoroutineScope()

    BackHandler(onBack = onBack)

    val permissionLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.RequestPermission(),
    ) { granted ->
        coroutineScope.launch {
            snackbarHostState.showSnackbar(
                if (granted) t("已授予通知权限", "Notification permission granted")
                else t("未授予通知权限", "Notification permission not granted"),
            )
        }
    }

    HuiniaoPageScaffold(
        title = t("开发者调试", "Developer tools"),
        onBack = onBack,
        topBarStyle = HuiniaoTopBarStyle.Large,
        snackbarHostState = snackbarHostState,
    ) { scope ->
        HuiniaoPageList(scope = scope, contentPadding = scope.contentPadding) {
            debugGroup("preview", t("通知预览", "Notification preview")) {
                item(key = "send_live") {
                    ActionButton(
                        text = t("立即发送「正在上课」实时更新预览", "Preview an in-class Live Update"),
                        icon = AppIcons.Bolt,
                        primary = true,
                    ) {
                        val message = ClassNotifier.previewLiveUpdate(context)
                        coroutineScope.launch { snackbarHostState.showSnackbar(message) }
                    }
                }
                item(key = "send_reminder") {
                    ActionButton(
                        text = t("发送「课前 15 分钟」提醒预览", "Preview a 15-minute reminder"),
                        icon = AppIcons.NotificationsActive,
                    ) {
                        val message = ClassNotifier.previewReminder(context)
                        coroutineScope.launch { snackbarHostState.showSnackbar(message) }
                    }
                }
                item(key = "clear") {
                    ActionButton(
                        text = t("清除实时通知 / 提醒", "Clear live updates / reminders"),
                        icon = AppIcons.DeleteSweep,
                    ) {
                        ClassNotifier.clearNotifications(context)
                        coroutineScope.launch { snackbarHostState.showSnackbar(t("已清除通知", "Notifications cleared")) }
                    }
                }
            }
            debugGroup("moves", t("课表排布", "Timetable layout")) {
                item(key = "clear_moves") {
                    ActionButton(
                        text = t("清除全部手动排布", "Clear all manual positions"),
                        icon = AppIcons.GridOff,
                    ) {
                        TimetableRepository.edit(t("撤销全部调课", "Reset all moves"), notify = false) {
                            com.irvingwu.huiniaotable.data.TimetableEdits.resetAll(it)
                        }
                        coroutineScope.launch { snackbarHostState.showSnackbar(t("已清除全部手动排布", "All manual positions cleared")) }
                    }
                }
            }
            debugGroup("status", t("运行状态", "Runtime status")) {
                item(key = "live_updates") {
                    DebugValueRow(
                        label = t("系统 Live Updates", "System Live Updates"),
                        value = if (ClassNotifier.liveUpdatesSupported) {
                            t("支持（Android 16+）", "Supported (Android 16+)")
                        } else {
                            t("不支持，降级为普通进度通知", "Unsupported; using a standard progress notification")
                        },
                    )
                }
                item(key = "notify_switch") {
                    DebugValueRow(
                        label = t("通知开关", "Notifications"),
                        value = if (state.classNotify) t("已开启", "On") else t("已关闭", "Off"),
                    )
                }
                item(key = "permission") {
                    DebugValueRow(
                        label = t("通知权限", "Notification permission"),
                        value = if (ClassNotifier.canPost(context)) t("已授予", "Granted") else t("未授予", "Not granted"),
                        bottomAction = if (!ClassNotifier.canPost(context) && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            {
                                Button(
                                    onClick = { permissionLauncher.launch(Manifest.permission.POST_NOTIFICATIONS) },
                                    modifier = Modifier.fillMaxWidth(),
                                    colors = ButtonDefaults.buttonColorsPrimary(),
                                ) { Text(t("申请通知权限", "Request notification permission")) }
                            }
                        } else null,
                    )
                }
                item(key = "term") {
                    DebugValueRow(
                        label = t("开学基准日", "Term start date"),
                        value = state.termStart?.toString() ?: t("未设置", "Not set"),
                    )
                }
                item(key = "week") {
                    DebugValueRow(
                        label = t("当前教学周", "Current week"),
                        value = t("第 ${state.currentWeek} 周", "Week ${state.currentWeek}"),
                    )
                }
                item(key = "entries") {
                    DebugValueRow(
                        label = t("课表课程数", "Timetable entries"),
                        value = t("${state.schedule?.courses?.size ?: 0} 节", "${state.schedule?.courses?.size ?: 0}"),
                    )
                }
                item(key = "sync") {
                    DebugValueRow(label = t("最近同步", "Last sync"), value = formatDebugTime(state.fetchedAt))
                }
            }
        }
    }
}

private fun LazyListScope.debugGroup(
    key: String,
    title: String,
    rows: CardListGroupScope.() -> Unit,
) {
    item(key = key) {
        PreferenceCategory(title = title)
        Card(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
            CardListGroup { rows() }
        }
    }
}

@Composable
private fun ActionButton(text: String, icon: androidx.compose.ui.graphics.vector.ImageVector, primary: Boolean = false, onClick: () -> Unit) {
    val colors = if (primary) {
        ButtonDefaults.buttonColorsPrimary()
    } else {
        ButtonDefaults.buttonColors(color = COUITheme.colorScheme.secondaryButton)
    }
    Button(
        onClick = onClick,
        modifier = Modifier.fillMaxWidth().padding(vertical = 4.dp),
        colors = colors,
    ) {
        Icon(icon, null, Modifier.size(18.dp))
        Spacer(Modifier.width(8.dp))
        Text(text)
    }
}

@Composable
private fun DebugValueRow(label: String, value: String, bottomAction: (@Composable () -> Unit)? = null) {
    BasicComponent(
        title = label,
        summary = value,
        startAction = {
            Icon(
                AppIcons.Science,
                contentDescription = null,
                tint = COUITheme.colorScheme.primary,
                modifier = Modifier.size(18.dp),
            )
        },
        bottomAction = bottomAction,
        insideMargin = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
    )
}

private val debugTimeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("MM-dd HH:mm")

private fun formatDebugTime(epochMillis: Long): String {
    if (epochMillis <= 0L) return t("尚未同步", "Never synced")
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(debugTimeFormatter)
}
