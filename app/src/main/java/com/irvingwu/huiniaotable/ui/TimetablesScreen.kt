package com.irvingwu.huiniaotable.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.irvingwu.huiniaotable.data.AppState
import com.irvingwu.huiniaotable.data.Timetable
import com.irvingwu.huiniaotable.data.TimetableEdits
import com.irvingwu.huiniaotable.data.TimetableRepository
import com.irvingwu.huiniaotable.t
import com.irvingwu.huiniaotable.ui.components.HuiniaoInputDialog
import com.irvingwu.huiniaotable.ui.components.HuiniaoPageList
import com.irvingwu.huiniaotable.ui.components.HuiniaoPageScaffold
import com.irvingwu.huiniaotable.ui.components.HuiniaoTopBarStyle
import com.irvingwu.huiniaotable.ui.icons.AppIcons
import com.irvingwu.huiniaotable.ui.timetable.ConfirmDialog
import com.irvingwu.huiniaotable.ui.timetable.applyEdit
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.basic.DropdownImpl
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.ListPopupColumn
import io.github.suqi8.coui.kmp.basic.PopupPositionProvider
import io.github.suqi8.coui.kmp.basic.TextButton
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.overlay.OverlayListPopup
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.preference.StepperPreference

private sealed interface NameRequest {
    data object Create : NameRequest
    data class Rename(val table: Timetable) : NameRequest
    data class Duplicate(val table: Timetable) : NameRequest
}

/**
 * 多课表管理：每个学期一张，开学日期、调课记录互不串扰。
 * 也在这里调整当前课表的教学周数与每天节数（手动建表时需要）。
 */
@Composable
fun TimetablesScreen(state: AppState, onBack: () -> Unit) {
    var nameRequest by remember { mutableStateOf<NameRequest?>(null) }
    var confirmDelete by remember { mutableStateOf<Timetable?>(null) }
    var menuFor by remember { mutableStateOf<Timetable?>(null) }
    val active = state.timetable
    HuiniaoPageScaffold(
        title = t("我的课表", "Timetables"),
        onBack = onBack,
        topBarStyle = HuiniaoTopBarStyle.Large,
        overlayContent = {
            nameRequest?.let { request ->
                NameDialog(
                    title = when (request) {
                        NameRequest.Create -> t("新建课表", "New timetable")
                        is NameRequest.Rename -> t("重命名", "Rename")
                        is NameRequest.Duplicate -> t("复制课表", "Duplicate timetable")
                    },
                    initial = when (request) {
                        NameRequest.Create -> t("新课表", "New timetable")
                        is NameRequest.Rename -> request.table.name
                        is NameRequest.Duplicate -> t("${request.table.name} 副本", "${request.table.name} copy")
                    },
                    onDismiss = { nameRequest = null },
                    onConfirm = { name ->
                        when (request) {
                            NameRequest.Create -> TimetableRepository.createTimetable(name)
                            is NameRequest.Rename -> TimetableRepository.renameTimetable(request.table.id, name)
                            is NameRequest.Duplicate -> TimetableRepository.createTimetable(name, copyFrom = request.table.id)
                        }
                        nameRequest = null
                    },
                )
            }
            ConfirmDialog(
                show = confirmDelete != null,
                title = t("删除「${confirmDelete?.name}」？", "Delete \"${confirmDelete?.name}\"?"),
                message = t("课表、开学日期和调课记录将永久删除，无法撤销。建议先在设置里导出备份。",
                    "The timetable, its start date and moves will be permanently deleted. Consider exporting a backup first."),
                confirm = t("删除", "Delete"),
                onConfirm = { confirmDelete?.let { TimetableRepository.deleteTimetable(it.id) }; confirmDelete = null },
                onDismiss = { confirmDelete = null },
            )
        },
    ) { scope ->
        HuiniaoPageList(scope = scope, modifier = Modifier.testTag("timetables_list")) {
            item(key = "all") {
                PreferenceCategory(title = t("全部课表", "All timetables"))
                Card(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                    CardListGroup {
                        state.library.timetables.forEach { table ->
                            item(key = table.id) {
                                val isActive = table.id == active?.id
                                BasicComponent(
                                    title = table.name,
                                    summary = listOfNotNull(
                                        if (isActive) t("正在使用", "In use") else null,
                                        t("${table.courses.size} 门课", "${table.courses.size} classes"),
                                        table.termStart?.let { t("开学 $it", "Starts $it") },
                                    ).joinToString(t("、", ", ")),
                                    selected = isActive,
                                    onClick = { TimetableRepository.switchTimetable(table.id) },
                                    endActions = {
                                        Box {
                                            IconButton(onClick = { menuFor = table }) {
                                                Icon(AppIcons.More, t("更多操作", "More actions"), Modifier.size(20.dp))
                                            }
                                            OverlayListPopup(
                                                show = menuFor?.id == table.id,
                                                alignment = PopupPositionProvider.Align.End,
                                                onDismissRequest = { menuFor = null },
                                            ) {
                                                val items = listOf(
                                                    DropdownItem(text = t("重命名", "Rename"), icon = { modifier -> Icon(AppIcons.Rename, null, modifier) }),
                                                    DropdownItem(text = t("复制课表", "Duplicate"), icon = { modifier -> Icon(AppIcons.ContentCopy, null, modifier) }),
                                                    DropdownItem(text = t("删除", "Delete"), icon = { modifier -> Icon(AppIcons.Delete, null, modifier) }, alert = true),
                                                )
                                                ListPopupColumn {
                                                    items.forEachIndexed { index, item ->
                                                        DropdownImpl(
                                                            item = item,
                                                            optionSize = items.size,
                                                            isSelected = false,
                                                            index = index,
                                                            onSelectedIndexChange = {
                                                                menuFor = null
                                                                when (index) {
                                                                    0 -> nameRequest = NameRequest.Rename(table)
                                                                    1 -> nameRequest = NameRequest.Duplicate(table)
                                                                    else -> confirmDelete = table
                                                                }
                                                            },
                                                        )
                                                    }
                                                }
                                            }
                                        }
                                    },
                                )
                            }
                        }
                    }
                }
            }
            if (active != null) item(key = "size") {
                PreferenceCategory(title = t("当前课表规模", "Current timetable size"))
                Card(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                    CardListGroup {
                        item(key = "weeks") {
                            StepperPreference(
                                value = active.weekCount,
                                onValueChange = { n ->
                                    applyEdit(t("教学周数改为 $n", "Set $n weeks")) { TimetableEdits.setWeekCount(it, n) }
                                },
                                title = t("教学周数", "Teaching weeks"),
                                minValue = 1,
                                maxValue = Timetable.MAX_WEEKS,
                                startAction = { PreferenceIcon(AppIcons.DateRange) },
                            )
                        }
                        item(key = "periods") {
                            StepperPreference(
                                value = active.periodCount,
                                onValueChange = { n ->
                                    applyEdit(t("每天节数改为 $n", "Set $n periods")) { TimetableEdits.setPeriodCount(it, n) }
                                },
                                title = t("每天节数", "Periods per day"),
                                minValue = 1,
                                maxValue = Timetable.MAX_PERIODS,
                                startAction = { PreferenceIcon(AppIcons.Schedule) },
                            )
                        }
                    }
                }
            }
            item(key = "create") {
                TextButton(
                    text = t("新建空白课表", "New blank timetable"),
                    onClick = { nameRequest = NameRequest.Create },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                    colors = ButtonDefaults.textButtonColorsPrimary(),
                )
            }
        }
    }
}

@Composable
private fun NameDialog(title: String, initial: String, onDismiss: () -> Unit, onConfirm: (String) -> Unit) {
    var name by remember(initial) { mutableStateOf(initial) }
    HuiniaoInputDialog(
        show = true,
        value = name,
        onValueChange = { name = it.take(60) },
        title = title,
        label = t("名称", "Name"),
        maxCount = 60,
        modifier = Modifier.testTag("timetable_name"),
        onDismissRequest = onDismiss,
        negative = DialogButtonBarAction(text = t("取消", "Cancel"), onClick = onDismiss),
        positive = DialogButtonBarAction(
            text = t("确定", "OK"),
            enabled = name.isNotBlank(),
            recommended = true,
            onClick = { onConfirm(name.trim()) },
        ),
    )
}
