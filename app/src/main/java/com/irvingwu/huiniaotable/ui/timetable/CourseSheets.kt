package com.irvingwu.huiniaotable.ui.timetable

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.irvingwu.huiniaotable.data.AppState
import com.irvingwu.huiniaotable.data.ClassTimes
import com.irvingwu.huiniaotable.data.Course
import com.irvingwu.huiniaotable.data.Occurrence
import com.irvingwu.huiniaotable.data.OccurrenceKey
import com.irvingwu.huiniaotable.data.Override
import com.irvingwu.huiniaotable.data.Timetable
import com.irvingwu.huiniaotable.data.TimetableEdits
import com.irvingwu.huiniaotable.data.cleanClassLabel
import com.irvingwu.huiniaotable.data.formatWeeks
import com.irvingwu.huiniaotable.data.weekdayName
import com.irvingwu.huiniaotable.data.weekdayShortName
import com.irvingwu.huiniaotable.t
import com.irvingwu.huiniaotable.ui.PreferenceIcon
import com.irvingwu.huiniaotable.ui.components.HuiniaoBottomSheet
import com.irvingwu.huiniaotable.ui.components.HuiniaoDialog
import com.irvingwu.huiniaotable.ui.icons.AppIcons
import com.irvingwu.huiniaotable.ui.theme.COURSE_COLOR_CHOICES
import com.irvingwu.huiniaotable.ui.theme.rememberCoursePalette
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.BasicComponentDefaults
import io.github.suqi8.coui.kmp.basic.ButtonDefaults
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.Chip
import io.github.suqi8.coui.kmp.basic.ColorSwatchPicker
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.Stepper
import io.github.suqi8.coui.kmp.basic.SmallTitle
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TextButton
import io.github.suqi8.coui.kmp.basic.TextField
import io.github.suqi8.coui.kmp.basic.TopTips
import io.github.suqi8.coui.kmp.basic.TopTipsDefaults
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.preference.PreferenceCategoryMarginStartType
import io.github.suqi8.coui.kmp.theme.COUITheme

/** 课程详情里可执行的操作。 */
internal sealed interface DetailAction {
    data class Edit(val course: Course) : DetailAction
    data class MoveTo(val key: OccurrenceKey) : DetailAction
    data class CopyTo(val key: OccurrenceKey) : DetailAction
    data class Skip(val key: OccurrenceKey) : DetailAction
    data class Restore(val key: OccurrenceKey) : DetailAction
    data class ResetCourse(val courseId: String) : DetailAction
    data class Delete(val courseId: String) : DetailAction
    data class Recolor(val courseId: String, val color: Int?) : DetailAction
}

/** 一次课的详情：信息、颜色、以及「仅本次」与「整门课」的操作。 */
@Composable
internal fun OccurrenceDetailSheet(
    state: AppState,
    occurrence: Occurrence?,
    onDismiss: () -> Unit,
    onAction: (DetailAction) -> Unit,
) {
    val timetable = state.timetable
    var visible by remember(occurrence?.key) { mutableStateOf(occurrence != null) }
    var pendingAction by remember(occurrence?.key) { mutableStateOf<DetailAction?>(null) }
    var confirmDelete by remember(occurrence?.key) { mutableStateOf(false) }
    if (occurrence == null || timetable == null) return
    val course = timetable.course(occurrence.course.id) ?: occurrence.course
    val override = timetable.overrides[occurrence.key]
    // 数据操作立即执行（不依赖收起动画）；需要打开新界面的操作等面板收起后再进行
    fun act(action: DetailAction) {
        if (action is DetailAction.Edit || action is DetailAction.MoveTo || action is DetailAction.CopyTo) pendingAction = action else onAction(action)
        visible = false
    }

    HuiniaoBottomSheet(
        show = visible,
        title = course.name,
        startAction = {
            IconButton(onClick = { visible = false }) { Icon(AppIcons.Close, t("关闭", "Close")) }
        },
        onDismissRequest = { visible = false },
        onDismissFinished = { pendingAction?.let(onAction); onDismiss() },
    ) {
        Column(
            Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp)
                .verticalScroll(rememberScrollState())
                .testTag("course_detail"),
            verticalArrangement = Arrangement.spacedBy(6.dp),
        ) {
            val time = ClassTimes.timeTextFor(occurrence.startSlot, occurrence.endSlot, state.schemeFor(course))
            TopTips(
                title = t("第${occurrence.week}周 ${weekdayName(occurrence.day)}",
                    "Week ${occurrence.week}, ${weekdayName(occurrence.day)}"),
                text = listOfNotNull(
                    t("第${occurrence.startSlot}-${occurrence.endSlot}节", "Periods ${occurrence.startSlot}–${occurrence.endSlot}") +
                        time.takeIf { it.isNotBlank() }?.let { t("（$it）", " ($it)") }.orEmpty(),
                    course.weekText,
                ).joinToString("\n"),
                modifier = Modifier.fillMaxWidth(),
                visible = true,
                startIcon = {
                    Icon(AppIcons.Schedule, null, Modifier.size(TopTipsDefaults.TitleIconSize), tint = COUITheme.colorScheme.primary)
                },
            )
            if (occurrence.moved) TopTips(
                text = t("本次已调整，原为第${occurrence.originWeek}周${weekdayName(course.dayOfWeek)}第${course.startSlot}-${course.endSlot}节",
                    "Rescheduled from week ${occurrence.originWeek}, ${weekdayName(course.dayOfWeek)} periods ${course.startSlot}–${course.endSlot}"),
                modifier = Modifier.fillMaxWidth(),
                visible = true,
                startIcon = {
                    Icon(AppIcons.Info, null, Modifier.size(TopTipsDefaults.IconSize), tint = COUITheme.colorScheme.primary)
                },
                cornerRadius = 16.dp,
            )
            Card(Modifier.fillMaxWidth()) {
                CardListGroup {
                    course.room?.let { room ->
                        item {
                            BasicComponent(
                                title = t("教室", "Room"),
                                summary = room,
                                startAction = { PreferenceIcon(AppIcons.LocationOn) },
                            )
                        }
                    }
                    course.teacher?.let { teacher ->
                        item {
                            BasicComponent(
                                title = t("教师", "Instructor"),
                                summary = teacher,
                                startAction = { PreferenceIcon(AppIcons.Person) },
                            )
                        }
                    }
                    course.classLabel?.let { classLabel ->
                        item {
                            BasicComponent(
                                title = t("教学班", "Class group"),
                                summary = classLabel.cleanClassLabel(),
                                startAction = { PreferenceIcon(AppIcons.Groups) },
                            )
                        }
                    }
                    course.attribute?.let { attribute ->
                        item {
                            BasicComponent(
                                title = t("课程属性", "Course type"),
                                summary = attribute,
                                startAction = { PreferenceIcon(AppIcons.Class) },
                            )
                        }
                    }
                    item {
                        BasicComponent(
                            title = t("作息方案", "Period schedule"),
                            summary = state.schemeFor(course).fullLabel,
                            startAction = { PreferenceIcon(AppIcons.Schedule) },
                        )
                    }
                    course.note?.let { note ->
                        item {
                            BasicComponent(
                                title = t("备注", "Note"),
                                summary = note,
                                startAction = { PreferenceIcon(AppIcons.EventNote) },
                            )
                        }
                    }
                }
            }

            PreferenceCategory(
                title = t("课程颜色", "Class colour"),
                marginStartType = PreferenceCategoryMarginStartType.Small,
            )
            Card(Modifier.fillMaxWidth()) {
                ColorChoices(
                    course.color,
                    onPick = { onAction(DetailAction.Recolor(course.id, it)) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 10.dp),
                )
            }

            PreferenceCategory(
                title = t("本次课", "This class"),
                marginStartType = PreferenceCategoryMarginStartType.Small,
            )
            Card(Modifier.fillMaxWidth()) {
                CardListGroup {
                    item {
                        ArrowPreference(
                            title = t("调到…", "Move…"),
                            startAction = { PreferenceIcon(AppIcons.Move) },
                            onClick = { act(DetailAction.MoveTo(occurrence.key)) },
                        )
                    }
                    item {
                        if (override != null) {
                            ArrowPreference(
                                title = t("恢复原位", "Restore"),
                                startAction = { PreferenceIcon(AppIcons.RestartAlt) },
                                onClick = { act(DetailAction.Restore(occurrence.key)) },
                            )
                        } else {
                            ArrowPreference(
                                title = t("本周停课", "Skip week"),
                                startAction = { PreferenceIcon(AppIcons.Skip) },
                                onClick = { act(DetailAction.Skip(occurrence.key)) },
                            )
                        }
                    }
                }
            }
            PreferenceCategory(
                title = t("整门课", "Whole course"),
                marginStartType = PreferenceCategoryMarginStartType.Small,
            )
            Card(Modifier.fillMaxWidth()) {
                CardListGroup {
                    item {
                        ArrowPreference(
                            title = t("编辑", "Edit"),
                            startAction = { PreferenceIcon(AppIcons.Edit) },
                            onClick = { act(DetailAction.Edit(course)) },
                        )
                    }
                    item {
                        ArrowPreference(
                            title = t("复制到…", "Copy…"),
                            startAction = { PreferenceIcon(AppIcons.ContentCopy) },
                            onClick = { act(DetailAction.CopyTo(occurrence.key)) },
                        )
                    }
                    if (timetable.hasOverrides(course.id)) item {
                        ArrowPreference(
                            title = t("撤销全部调课", "Reset moves"),
                            startAction = { PreferenceIcon(AppIcons.RestartAlt) },
                            onClick = { act(DetailAction.ResetCourse(course.id)) },
                        )
                    }
                    item {
                        ArrowPreference(
                            title = t("删除课程", "Delete"),
                            titleColor = BasicComponentDefaults.titleColor(color = COUITheme.colorScheme.red),
                            startAction = { PreferenceIcon(AppIcons.Delete) },
                            onClick = { confirmDelete = true },
                        )
                    }
                }
            }
            Spacer(Modifier.size(8.dp))
        }
    }
    ConfirmDialog(
        show = confirmDelete,
        title = t("删除「${course.name}」？", "Delete \"${course.name}\"?"),
        message = t("这门课在所有周的安排都会删除，可以撤销。", "All weeks of this class will be removed. You can undo this."),
        confirm = t("删除", "Delete"),
        onConfirm = { confirmDelete = false; act(DetailAction.Delete(course.id)) },
        onDismiss = { confirmDelete = false },
    )
}

/** 课程颜色：自动（按课程名）+ 12 个色相。 */
@Composable
internal fun ColorChoices(current: Int?, onPick: (Int?) -> Unit, modifier: Modifier = Modifier) {
    val palette = rememberCoursePalette()
    val swatches = remember(palette) {
        COURSE_COLOR_CHOICES.map { argb -> palette.forCourse(Course("", color = argb)).container }
    }
    Column(modifier, verticalArrangement = Arrangement.spacedBy(12.dp)) {
        Chip(
            selected = current == null,
            onClick = { onPick(null) },
            label = t("自动配色", "Automatic colour"),
        )
        ColorSwatchPicker(
            colors = swatches,
            selectedIndex = COURSE_COLOR_CHOICES.indexOf(current),
            onSwatchSelected = { index -> onPick(COURSE_COLOR_CHOICES[index]) },
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        )
    }
}

@Composable
internal fun ConfirmDialog(show: Boolean, title: String, message: String, confirm: String, onConfirm: () -> Unit, onDismiss: () -> Unit) {
    HuiniaoDialog(show = show, title = title, summary = message, onDismissRequest = onDismiss) {
        DialogButtonBar(
            negative = DialogButtonBarAction(text = t("取消", "Cancel"), onClick = onDismiss),
            positive = DialogButtonBarAction(text = confirm, recommended = true, onClick = onConfirm),
        )
    }
}

/** 编辑器要编辑的课程：[course.id] 为空表示新建。 */
internal data class EditorRequest(val course: Course)

/**
 * 课程编辑器：新建与编辑共用。修改的是整门课（所有未单独调整过的周）。
 * 必填：课程名、至少一个教学周；时间冲突只提示，不阻止保存（真实课表里确实存在冲突课）。
 */
@OptIn(ExperimentalLayoutApi::class)
@Composable
internal fun CourseEditorSheet(
    timetable: Timetable,
    request: EditorRequest?,
    onDismiss: () -> Unit,
    onSave: (Course) -> Unit,
    onDelete: ((Course) -> Unit)? = null,
) {
    var visible by remember(request) { mutableStateOf(request != null) }
    var confirmDelete by remember(request) { mutableStateOf(false) }
    if (request == null) return
    val original = request.course
    val isNew = original.id.isBlank()
    val weekCount = maxOf(timetable.weekCount, original.weeks.maxOrNull() ?: 0, 16)
    var name by rememberSaveable(request) { mutableStateOf(original.name) }
    var room by rememberSaveable(request) { mutableStateOf(original.room.orEmpty()) }
    var teacher by rememberSaveable(request) { mutableStateOf(original.teacher.orEmpty()) }
    var note by rememberSaveable(request) { mutableStateOf(original.note.orEmpty()) }
    var attribute by rememberSaveable(request) { mutableStateOf(original.attribute.orEmpty()) }
    var day by rememberSaveable(request) { mutableIntStateOf(original.dayOfWeek) }
    var start by rememberSaveable(request) { mutableIntStateOf(original.startSlot) }
    var end by rememberSaveable(request) { mutableIntStateOf(original.endSlot) }
    var weeks by rememberSaveable(request) { mutableStateOf(original.weeks.ifEmpty { (1..weekCount).toList() }.toSet().toList()) }
    var color by rememberSaveable(request) { mutableStateOf(original.color) }
    val periods = maxOf(timetable.periodCount, end)

    val draft = original.copy(name = name.trim(), room = room.trim().ifBlank { null }, teacher = teacher.trim().ifBlank { null },
        note = note.trim().ifBlank { null }, attribute = attribute.trim().ifBlank { null }, dayOfWeek = day, startSlot = start, endSlot = end, rowIndex = start - 1,
        weeks = weeks.sorted(), color = color, manual = original.manual || isNew)
    val error = when {
        name.isBlank() -> t("请填写课程名", "Enter a class name")
        weeks.isEmpty() -> t("至少选择一个教学周", "Choose at least one week")
        else -> null
    }
    val conflictWeeks = remember(draft, timetable) {
        draft.weeks.filter { week ->
            val own = timetable.occurrencesInWeek(week).filter { it.course.id == original.id && !it.moved }.mapTo(HashSet()) { it.key }
            TimetableEdits.fits(timetable, week, day, start, end - start + 1, own) == com.irvingwu.huiniaotable.data.Rejection.Conflict
        }
    }

    HuiniaoBottomSheet(
        show = visible,
        title = if (isNew) t("新建课程", "New class") else t("编辑课程", "Edit class"),
        startAction = {
            IconButton(onClick = { visible = false }) { Icon(AppIcons.Close, t("关闭", "Close")) }
        },
        endAction = {
            IconButton(enabled = error == null, onClick = { onSave(draft); visible = false }, modifier = Modifier.testTag("editor_save")) {
                Icon(AppIcons.Check, t("保存", "Save"))
            }
        },
        onDismissRequest = { visible = false },
        onDismissFinished = onDismiss,
    ) {
        Column(
            Modifier.fillMaxWidth()
                .padding(horizontal = 16.dp)
                .padding(bottom = 12.dp)
                .heightIn(max = 640.dp)
                .verticalScroll(rememberScrollState())
                .testTag("course_editor"),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            EditorLabel(t("课程信息", "Class information"))
            EditorCard {
                TextField(value = name, onValueChange = { name = it.take(80) }, label = t("课程名", "Class name"), singleLine = true,
                    useLabelAsPlaceholder = false, modifier = Modifier.fillMaxWidth().testTag("editor_name"))
                TextField(value = room, onValueChange = { room = it.take(80) }, label = t("教室", "Room"), singleLine = true,
                    useLabelAsPlaceholder = false, modifier = Modifier.fillMaxWidth())
                TextField(value = teacher, onValueChange = { teacher = it.take(80) }, label = t("教师", "Instructor"), singleLine = true,
                    useLabelAsPlaceholder = false, modifier = Modifier.fillMaxWidth())
                TextField(value = attribute, onValueChange = { attribute = it.take(20) }, label = t("课程属性（如必修、选修）", "Course type (e.g. required)"), singleLine = true,
                    useLabelAsPlaceholder = false, modifier = Modifier.fillMaxWidth())
            }

            EditorLabel(t("星期", "Day"))
            EditorCard(vertical = false) {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    (1..7).forEach { d ->
                        Chip(
                            selected = d == day,
                            onClick = { day = d },
                            label = weekdayShortName(d),
                            modifier = Modifier.weight(1f),
                            minWidth = 0.dp,
                            insideMargin = CompactChipMargin,
                        )
                    }
                }
            }
            EditorLabel(t("节次", "Periods"))
            EditorCard(vertical = false) {
                Row(horizontalArrangement = Arrangement.spacedBy(24.dp)) {
                    LabeledStepper(t("开始", "From"), start, 1..periods) { start = it; if (end < it) end = it }
                    LabeledStepper(t("结束", "To"), end, start..Timetable.MAX_PERIODS) { end = it }
                }
            }
            EditorLabel(t("教学周：${formatWeeks(weeks)}", formatWeeks(weeks)))
            EditorCard {
                Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                    PresetChip(t("全部", "All"), weeks.size == weekCount, Modifier.weight(1f)) { weeks = (1..weekCount).toList() }
                    PresetChip(t("单周", "Odd"), weeks.isNotEmpty() && weeks.all { it % 2 == 1 } && weeks.size == (weekCount + 1) / 2, Modifier.weight(1f)) { weeks = (1..weekCount step 2).toList() }
                    PresetChip(t("双周", "Even"), weeks.isNotEmpty() && weeks.all { it % 2 == 0 } && weeks.size == weekCount / 2, Modifier.weight(1f)) { weeks = (2..weekCount step 2).toList() }
                    PresetChip(t("清空", "None"), weeks.isEmpty(), Modifier.weight(1f)) { weeks = emptyList() }
                }
                FlowRow(horizontalArrangement = Arrangement.spacedBy(6.dp), verticalArrangement = Arrangement.spacedBy(6.dp), maxItemsInEachRow = 8) {
                    (1..weekCount).forEach { w ->
                        Chip(
                            selected = w in weeks,
                            onClick = { weeks = if (w in weeks) weeks - w else weeks + w },
                            label = w.toString(),
                            modifier = Modifier.width(36.dp),
                            minWidth = 0.dp,
                            insideMargin = CompactChipMargin,
                        )
                    }
                }
            }
            EditorLabel(t("颜色", "Colour"))
            EditorCard {
                ColorChoices(color, onPick = { color = it })
            }
            EditorLabel(t("备注", "Note"))
            EditorCard {
                TextField(value = note, onValueChange = { note = it.take(500) }, label = t("备注", "Note"),
                    useLabelAsPlaceholder = false, modifier = Modifier.fillMaxWidth())
            }

            if (conflictWeeks.isNotEmpty()) Text(
                t("与其它课程时间冲突：${formatWeeks(conflictWeeks)}", "Overlaps another class in ${formatWeeks(conflictWeeks).lowercase()}"),
                style = COUITheme.textStyles.bodyS,
                color = COUITheme.colorScheme.error,
            )
            error?.let { Text(it, style = COUITheme.textStyles.bodyS, color = COUITheme.colorScheme.error) }
            if (!isNew && onDelete != null) TextButton(text = t("删除课程", "Delete class"), onClick = { confirmDelete = true },
                modifier = Modifier.fillMaxWidth().padding(bottom = 12.dp), colors = ButtonDefaults.textButtonColors(textColor = COUITheme.colorScheme.error))
        }
    }
    ConfirmDialog(
        show = confirmDelete,
        title = t("删除「${original.name}」？", "Delete \"${original.name}\"?"),
        message = t("这门课在所有周的安排都会删除，可以撤销。", "All weeks of this class will be removed. You can undo this."),
        confirm = t("删除", "Delete"),
        onConfirm = { confirmDelete = false; onDelete?.invoke(original); visible = false },
        onDismiss = { confirmDelete = false },
    )
}

/** 面板内的小标题：使用 COUI 强调色，与下方卡片形成清晰分组。 */
@Composable
private fun EditorLabel(text: String) = SmallTitle(
    text = text,
    textColor = COUITheme.colorScheme.primary,
    insideMargin = PaddingValues(0.dp, 8.dp),
)

/** 面板内的内容卡片：与主页课程详情弹窗保持一致的中性卡片底色。 */
@Composable
private fun EditorCard(vertical: Boolean = true, content: @Composable () -> Unit) {
    Card(Modifier.fillMaxWidth()) {
        if (vertical) {
            Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) { content() }
        } else {
            Box(Modifier.padding(16.dp)) { content() }
        }
    }
}

private val CompactChipMargin = PaddingValues(horizontal = 4.dp)

@Composable
private fun PresetChip(
    text: String,
    selected: Boolean,
    modifier: Modifier = Modifier,
    icon: ImageVector? = null,
    onClick: () -> Unit,
) {
    Chip(
        selected = selected,
        onClick = onClick,
        label = text,
        modifier = modifier,
        icon = icon?.let { vector -> { Icon(vector, null, Modifier.size(16.dp)) } },
        minWidth = 0.dp,
        insideMargin = CompactChipMargin,
    )
}

@Composable
private fun LabeledStepper(label: String, value: Int, range: IntRange, onChange: (Int) -> Unit) {
    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(4.dp)) {
        Text(label, style = COUITheme.textStyles.bodyS, color = COUITheme.colorScheme.labelSecondaryVariant)
        Stepper(
            value = value,
            onValueChange = onChange,
            minValue = range.first,
            maxValue = range.last,
        )
    }
}

/** 选择周次的对话框（调课 / 复制到某周、跳转到某周共用）。 */
@Composable
internal fun WeekPickerDialog(show: Boolean, title: String, current: Int, thisWeek: Int, maxWeek: Int, onSelect: (Int) -> Unit, onDismiss: () -> Unit) {
    HuiniaoDialog(show = show, title = title, onDismissRequest = onDismiss) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 18.dp).heightIn(max = 360.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
            (1..maxWeek).chunked(5).forEach { group ->
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    group.forEach { week ->
                        PresetChip(
                            text = week.toString(),
                            selected = week == current,
                            modifier = Modifier.weight(1f),
                            icon = if (week == thisWeek) AppIcons.Week else null,
                        ) { onSelect(week) }
                    }
                    repeat(5 - group.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            TopTips(
                text = t("带日历图标的是本周", "The week with a calendar icon is the current week"),
                visible = true,
                startIcon = {
                    Icon(AppIcons.Info, null, Modifier.size(TopTipsDefaults.IconSize), tint = COUITheme.colorScheme.primary)
                },
                cornerRadius = 16.dp,
            )
        }
        DialogButtonBar(
            negative = DialogButtonBarAction(text = t("取消", "Cancel"), onClick = onDismiss),
            positive = null,
        )
    }
}

/** 已停课 / 被调走的周，用于详情和课程页的说明。 */
internal fun Timetable.changeSummary(courseId: String): String? {
    val entries = overridesOf(courseId)
    if (entries.isEmpty()) return null
    val skipped = entries.filter { it.second == Override.Cancelled }.map { it.first.originWeek }
    val moved = entries.filter { it.second is Override.Moved }.map { it.first.originWeek }
    return listOfNotNull(
        moved.takeIf { it.isNotEmpty() }?.let { t("调课：${formatWeeks(it)}", "Moved: ${formatWeeks(it)}") },
        skipped.takeIf { it.isNotEmpty() }?.let { t("停课：${formatWeeks(it)}", "Skipped: ${formatWeeks(it)}") },
    ).joinToString(t("、", ", "))
}
