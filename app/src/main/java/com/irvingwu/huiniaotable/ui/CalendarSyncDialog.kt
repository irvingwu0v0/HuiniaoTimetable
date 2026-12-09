package com.irvingwu.huiniaotable.ui

import androidx.compose.runtime.Composable
import com.irvingwu.huiniaotable.data.AppState
import com.irvingwu.huiniaotable.t
import com.irvingwu.huiniaotable.ui.components.HuiniaoDialog
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction

@Composable
fun CalendarSyncDialog(
    show: Boolean,
    state: AppState,
    onDismissRequest: () -> Unit,
    onConfirmSync: () -> Unit,
    onClearSync: () -> Unit,
    onNavigateToSetTermStart: () -> Unit,
) {
    val hasClasses = !state.schedule?.courses.isNullOrEmpty()
    HuiniaoDialog(
        show = show,
        title = t("同步到系统日历", "Sync to calendar"),
        summary = when {
            state.needsTermStart -> t("先设置开学日期，以便确定每节课的上课日期。", "Set the term start to put each class on the correct date.")
            !hasClasses -> t("当前课表没有可同步的课程。", "There are no scheduled classes to sync.")
            else -> t("同步第 1–${state.lastTeachingWeek} 周的课程。再次同步会更新原日程。", "Sync weeks 1–${state.lastTeachingWeek}. Syncing again updates existing events.")
        },
        onDismissRequest = onDismissRequest,
    ) {
        DialogButtonBar(
            negative = DialogButtonBarAction(text = t("取消", "Cancel"), onClick = onDismissRequest),
            positive = when {
                state.needsTermStart -> DialogButtonBarAction(
                    text = t("设置开学日期", "Set term start"),
                    recommended = true,
                    onClick = { onDismissRequest(); onNavigateToSetTermStart() },
                )
                hasClasses -> DialogButtonBarAction(
                    text = t("同步课程", "Sync classes"),
                    recommended = true,
                    onClick = { onDismissRequest(); onConfirmSync() },
                )
                else -> null
            },
            neutral = if (hasClasses && !state.needsTermStart) {
                DialogButtonBarAction(text = t("清除已导入的日程", "Clear imported events"), onClick = { onDismissRequest(); onClearSync() })
            } else {
                null
            },
        )
    }
}
