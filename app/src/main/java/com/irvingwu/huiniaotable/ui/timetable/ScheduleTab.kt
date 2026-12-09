package com.irvingwu.huiniaotable.ui.timetable

import androidx.compose.animation.AnimatedContent
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.animation.togetherWith
import androidx.compose.foundation.background
import androidx.compose.foundation.focusable
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.systemGestureExclusion
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.withFrameNanos
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.key.Key
import androidx.compose.ui.input.key.KeyEventType
import androidx.compose.ui.input.key.isCtrlPressed
import androidx.compose.ui.input.key.isMetaPressed
import androidx.compose.ui.input.key.isShiftPressed
import androidx.compose.ui.input.key.key
import androidx.compose.ui.input.key.onPreviewKeyEvent
import androidx.compose.ui.input.key.type
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.irvingwu.huiniaotable.data.AppState
import com.irvingwu.huiniaotable.data.BoardView
import com.irvingwu.huiniaotable.data.Course
import com.irvingwu.huiniaotable.data.EditResult
import com.irvingwu.huiniaotable.data.EditScope
import com.irvingwu.huiniaotable.data.Occurrence
import com.irvingwu.huiniaotable.data.OccurrenceKey
import com.irvingwu.huiniaotable.data.Rejection
import com.irvingwu.huiniaotable.data.Timetable
import com.irvingwu.huiniaotable.data.TimetableEdits
import com.irvingwu.huiniaotable.data.TimetableRepository
import com.irvingwu.huiniaotable.data.conflictsAmong
import com.irvingwu.huiniaotable.data.weekdayShortName
import com.irvingwu.huiniaotable.t
import com.irvingwu.huiniaotable.ui.EmptySchedulePlaceholder
import com.irvingwu.huiniaotable.ui.components.HuiniaoDialog
import com.irvingwu.huiniaotable.ui.components.HuiniaoPageScaffold
import com.irvingwu.huiniaotable.ui.components.HuiniaoTopBarStyle
import com.irvingwu.huiniaotable.ui.components.pageScroll
import com.irvingwu.huiniaotable.ui.PickDateDialog
import com.irvingwu.huiniaotable.ui.icons.AppIcons
import com.irvingwu.huiniaotable.ui.theme.LocalUiPrefs
import io.github.suqi8.coui.kmp.anim.SinOutEasing
import io.github.suqi8.coui.kmp.anim.couiSpring
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.DropdownImpl
import io.github.suqi8.coui.kmp.basic.DropdownItem
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.ListPopupColumn
import io.github.suqi8.coui.kmp.basic.PopupPositionProvider
import io.github.suqi8.coui.kmp.basic.TopTips
import io.github.suqi8.coui.kmp.basic.TopTipsDefaults
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.overlay.OverlayListPopup
import io.github.suqi8.coui.kmp.theme.COUITheme
import java.time.LocalDate

internal fun rejectionText(reason: Rejection): String = when (reason) {
    Rejection.Conflict -> t("那个时间已经有课了", "Another class is already there")
    Rejection.OutOfBounds -> t("超出课表范围", "That is outside the timetable")
    Rejection.NotFound -> t("课程已不存在", "That class no longer exists")
}

/** 执行一次课表编辑；被拒绝时给出原因。 */
internal fun applyEdit(label: String, op: (Timetable) -> EditResult): Boolean {
    val rejection = TimetableRepository.edit(label, op = op)
    rejection?.let { TimetableRepository.notify(rejectionText(it)) }
    return rejection == null
}

/**
 * 课表页：周 / 日视图、拖动调课、多选批量操作、撤销重做与键盘快捷键。
 *
 * 快捷键：←/→ 或 PgUp/PgDn 翻周，T 回到本周，V 切换视图，Ctrl+Z / Ctrl+Shift+Z（Ctrl+Y）撤销重做，
 * Ctrl+A 全选本周，Esc 取消；选中一门课时方向键移动、Shift+↑/↓ 调整节数，Delete 删除。
 */
@Composable
fun ScheduleTab(state: AppState, onImport: () -> Unit, onOpenTimetables: () -> Unit) {
    val timetable = state.timetable
    val prefs = LocalUiPrefs.current
    var editor by remember { mutableStateOf<EditorRequest?>(null) }
    if (timetable == null || timetable.courses.isEmpty()) {
        HuiniaoPageScaffold(
            title = t("课表", "Timetable"),
            topBarStyle = HuiniaoTopBarStyle.Small,
            overlayContent = {
                timetable?.let { CourseEditorSheet(it, editor, onDismiss = { editor = null }, onSave = ::saveCourse) }
            },
        ) { pageScope ->
            EmptySchedulePlaceholder(
                scope = pageScope,
                hasData = false,
                onImport = onImport,
                onCreate = { editor = EditorRequest(newCourse(timetable, 1, 1)) },
            )
        }
        return
    }
    val colors = COUITheme.colorScheme
    val week = state.selectedWeek
    var view by rememberSaveable { mutableStateOf(prefs.defaultView) }
    var selection by remember(week, timetable.id) { mutableStateOf(emptySet<OccurrenceKey>()) }
    var pending by remember(timetable.id) { mutableStateOf<PendingPlacement?>(null) }
    var pickWeekFor by remember { mutableStateOf<PendingPlacement?>(null) }
    var detailKey by remember { mutableStateOf<OccurrenceKey?>(null) }
    var weekPicker by rememberSaveable { mutableStateOf(false) }
    var termPicker by rememberSaveable { mutableStateOf(false) }
    var batchColor by remember { mutableStateOf(false) }
    var confirmBatchDelete by remember { mutableStateOf(false) }
    var showOverflow by remember { mutableStateOf(false) }
    var ctrlHeld by remember { mutableStateOf(false) }
    var lastWeek by remember { mutableIntStateOf(week) }
    val direction = if (week >= lastWeek) 1 else -1
    LaunchedEffect(week) { lastWeek = week }

    val dates = state.datesOf(week)
    val columns = state.visibleDays(week).map { day ->
        val date = dates.getOrNull(day - 1)
        BoardColumn(day, date?.let { state.displayDayOfWeek(it, week) } ?: day, date, date?.let(state::isOffDay) == true)
    }
    val periods = timetable.periodCount.let { if (prefs.hideLastTwo && it > 2) it - 2 else it }
    val occurrences = state.occurrencesInWeek(week)
    val conflicts = remember(occurrences) { conflictsAmong(occurrences) }
    var dayIndex by rememberSaveable(week) {
        mutableIntStateOf(columns.indexOfFirst { it.date == LocalDate.now() }.coerceAtLeast(0))
    }
    val scope = prefs.editScope
    val focus = remember { FocusRequester() }
    LaunchedEffect(Unit) {
        withFrameNanos { }
        runCatching { focus.requestFocus() }
    }

    fun selected(): List<Occurrence> = occurrences.filter { it.key in selection }
    fun moveBy(o: Occurrence, dayDelta: Int, slotDelta: Int) {
        applyEdit(t("移动《${o.course.name}》", "Move ${o.course.name}")) {
            TimetableEdits.move(it, o.key, week, o.day + dayDelta, o.startSlot + slotDelta, scope)
        }.also { ok -> if (ok) selection = emptySet() }
    }
    fun deleteSelection() {
        val items = selected()
        if (items.isEmpty()) return
        if (scope == EditScope.ThisWeek) {
            applyEdit(t("第${week}周停课 ${items.size} 节", "Skip ${items.size} class(es) in week $week")) { TimetableEdits.cancel(it, items.map { o -> o.key }) }
            selection = emptySet()
        } else confirmBatchDelete = true
    }

    val keyHandler = Modifier.onPreviewKeyEvent { event ->
        if (event.key == Key.CtrlLeft || event.key == Key.CtrlRight || event.key == Key.MetaLeft || event.key == Key.MetaRight) {
            ctrlHeld = event.type == KeyEventType.KeyDown
        }
        if (event.type != KeyEventType.KeyDown) return@onPreviewKeyEvent false
        val ctrl = event.isCtrlPressed || event.isMetaPressed
        val single = selected().singleOrNull()
        when {
            ctrl && event.key == Key.Z && event.isShiftPressed -> TimetableRepository.redo()
            ctrl && event.key == Key.Z -> TimetableRepository.undo()
            ctrl && event.key == Key.Y -> TimetableRepository.redo()
            ctrl && event.key == Key.A -> selection = occurrences.mapTo(HashSet()) { it.key }
            event.key == Key.Escape -> { selection = emptySet(); pending = null }
            (event.key == Key.Delete || event.key == Key.Backspace) && selection.isNotEmpty() -> deleteSelection()
            single != null && event.isShiftPressed && event.key == Key.DirectionDown ->
                applyEdit(t("调整《${single.course.name}》节数", "Resize ${single.course.name}")) { TimetableEdits.resize(it, single.key, single.span + 1, scope) }
            single != null && event.isShiftPressed && event.key == Key.DirectionUp && single.span > 1 ->
                applyEdit(t("调整《${single.course.name}》节数", "Resize ${single.course.name}")) { TimetableEdits.resize(it, single.key, single.span - 1, scope) }
            single != null && event.key == Key.DirectionLeft -> moveBy(single, -1, 0)
            single != null && event.key == Key.DirectionRight -> moveBy(single, 1, 0)
            single != null && event.key == Key.DirectionUp -> moveBy(single, 0, -1)
            single != null && event.key == Key.DirectionDown -> moveBy(single, 0, 1)
            event.key == Key.DirectionLeft || event.key == Key.PageUp -> TimetableRepository.selectWeek(week - 1)
            event.key == Key.DirectionRight || event.key == Key.PageDown -> TimetableRepository.selectWeek(week + 1)
            event.key == Key.T -> TimetableRepository.backToCurrentWeek()
            event.key == Key.V -> view = if (view == BoardView.Week) BoardView.Day else BoardView.Week
            else -> return@onPreviewKeyEvent false
        }
        true
    }

    // ---- 情境栏：多选 / 待放置 / 冲突 / 开学日期提醒，同一位置按优先级显示
    val bar = when {
        pending != null -> "pending"
        selection.isNotEmpty() -> "selection"
        state.needsTermStart -> "term"
        week != state.currentWeek -> "other"
        conflicts.isNotEmpty() -> "conflict"
        else -> "none"
    }

    HuiniaoPageScaffold(
        overlayContent = {
                WeekPickerDialog(weekPicker, t("跳转到", "Go to week"), week, state.currentWeek, state.maxWeek,
                    onSelect = { TimetableRepository.selectWeek(it); weekPicker = false }, onDismiss = { weekPicker = false })
                WeekPickerDialog(pickWeekFor != null, if (pickWeekFor?.copy == true) t("复制到哪一周？", "Copy to which week?") else t("调到哪一周？", "Move to which week?"),
                    week, state.currentWeek, state.maxWeek,
                    onSelect = { target -> pending = pickWeekFor; pickWeekFor = null; TimetableRepository.selectWeek(target); view = BoardView.Week },
                    onDismiss = { pickWeekFor = null })
                if (termPicker) PickDateDialog(title = t("开学日期", "Term start"), current = state.termStart,
                    onDismiss = { termPicker = false }, onConfirm = { TimetableRepository.setTermStart(it); termPicker = false })

                OccurrenceDetailSheet(state, detailKey?.let { key -> occurrences.firstOrNull { it.key == key } }, onDismiss = { detailKey = null }) { action ->
                    when (action) {
                        is DetailAction.Edit -> editor = EditorRequest(action.course)
                        is DetailAction.MoveTo, is DetailAction.CopyTo -> {
                            val key = if (action is DetailAction.MoveTo) action.key else (action as DetailAction.CopyTo).key
                            val o = timetable.occurrence(key) ?: return@OccurrenceDetailSheet
                            pickWeekFor = PendingPlacement(key, action is DetailAction.CopyTo, o.course.name, o.span)
                        }
                        is DetailAction.Skip -> applyEdit(t("第${action.key.originWeek}周停课", "Skip week ${action.key.originWeek}")) { TimetableEdits.cancel(it, listOf(action.key)) }
                        is DetailAction.Restore -> applyEdit(t("恢复原位", "Restore class")) { TimetableEdits.restore(it, action.key) }
                        is DetailAction.ResetCourse -> applyEdit(t("撤销该课全部调课", "Reset class moves")) { TimetableEdits.resetCourse(it, action.courseId) }
                        is DetailAction.Delete -> applyEdit(t("删除课程", "Delete class")) { TimetableEdits.delete(it, listOf(action.courseId)) }
                        is DetailAction.Recolor -> applyEdit(t("更改颜色", "Change colour"), ) { TimetableEdits.recolor(it, listOf(action.courseId), action.color) }
                    }
                }
                CourseEditorSheet(timetable, editor, onDismiss = { editor = null }, onSave = ::saveCourse)

                if (batchColor) androidx.compose.runtime.key("batchColor") {
                    HuiniaoDialog(show = true, title = t("设置颜色", "Set colour"), onDismissRequest = { batchColor = false }) {
                        Box(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 18.dp)) {
                            ColorChoices(null, onPick = { color ->
                                val ids = selected().map { it.course.id }
                                applyEdit(t("更改 ${ids.size} 门课的颜色", "Recolour ${ids.size} class(es)")) { TimetableEdits.recolor(it, ids, color) }
                                batchColor = false
                                selection = emptySet()
                            })
                        }
                        DialogButtonBar(
                            negative = DialogButtonBarAction(text = t("取消", "Cancel"), onClick = { batchColor = false }),
                            positive = null,
                        )
                    }
                }
                ConfirmDialog(
                    show = confirmBatchDelete,
                    title = t("删除选中的课程？", "Delete selected classes?"),
                    message = t("选中课程在所有周的安排都会删除，可以撤销。", "All weeks of the selected classes will be removed. You can undo this."),
                    confirm = t("删除", "Delete"),
                    onConfirm = {
                        val ids = selected().map { it.course.id }.distinct()
                        applyEdit(t("删除 ${ids.size} 门课", "Delete ${ids.size} class(es)")) { TimetableEdits.delete(it, ids) }
                        confirmBatchDelete = false
                        selection = emptySet()
                    },
                    onDismiss = { confirmBatchDelete = false },
                )
        },
        modifier = Modifier.focusRequester(focus).focusable().then(keyHandler).testTag("schedule_tab"),
        title = t("第 $week 周", "Week $week"),
        subtitle = timetable.name,
        topBarStyle = HuiniaoTopBarStyle.Small,
        onTitleClick = { weekPicker = true },
        actions = {
            ToolbarIcon(if (view == BoardView.Week) AppIcons.List else AppIcons.ViewWeek,
                if (view == BoardView.Week) t("切换到日视图", "Day view") else t("切换到周视图", "Week view"), true) {
                view = if (view == BoardView.Week) BoardView.Day else BoardView.Week
            }
            Box {
                ToolbarIcon(AppIcons.More, t("更多", "More"), true) { showOverflow = true }
                OverlayListPopup(
                    show = showOverflow,
                    alignment = PopupPositionProvider.Align.End,
                    onDismissRequest = { showOverflow = false },
                ) {
                    val items = listOf(
                        DropdownItem(
                            text = t("撤销", "Undo"),
                            enabled = state.history.canUndo,
                            icon = { modifier -> Icon(AppIcons.Undo, null, modifier) },
                            summary = state.history.undoLabel,
                        ),
                        DropdownItem(
                            text = t("重做", "Redo"),
                            enabled = state.history.canRedo,
                            icon = { modifier -> Icon(AppIcons.Redo, null, modifier) },
                            summary = state.history.redoLabel,
                        ),
                        DropdownItem(
                            text = t("管理课表", "Manage timetables"),
                            icon = { modifier -> Icon(AppIcons.Settings, null, modifier) },
                        ),
                    )
                    ListPopupColumn {
                        items.forEachIndexed { index, item ->
                            DropdownImpl(
                                item = item,
                                optionSize = items.size,
                                isSelected = false,
                                index = index,
                                onSelectedIndexChange = {
                                    showOverflow = false
                                    when (index) {
                                        0 -> TimetableRepository.undo()
                                        1 -> TimetableRepository.redo()
                                        else -> onOpenTimetables()
                                    }
                                },
                            )
                        }
                    }
                }
            }
        },
        topBarBottomContent = {},
    ) { pageScope ->
    Column(Modifier.pageScroll(pageScope).padding(pageScope.contentPadding).padding(horizontal = 16.dp)) {
        // ---- 情境栏：多选 / 待放置 / 冲突 / 开学日期提醒，同一位置按优先级显示
        AnimatedContent(
            bar,
            transitionSpec = {
                fadeIn(couiSpring(0.3f, 0.1f)) togetherWith fadeOut(tween(120, easing = SinOutEasing))
            },
            label = "ContextBar",
        ) { mode ->
            when (mode) {
                "pending" -> ContextTip(
                    icon = AppIcons.Move,
                    text = if (pending?.copy == true) t("点选位置放置《${pending?.name}》副本，可先翻到其它周", "Tap a slot for the copy of ${pending?.name}. You can switch weeks first.")
                    else t("点选位置放置《${pending?.name}》，可先翻到其它周", "Tap a slot for ${pending?.name}. You can switch weeks first."),
                    onClose = { pending = null },
                )
                "selection" -> ContextBar(
                    icon = AppIcons.SelectAll,
                    text = t("已选 ${selection.size} 节", "${selection.size} selected"),
                ) {
                    ToolbarIcon(AppIcons.Palette, t("设置颜色", "Set colour"), true) { batchColor = true }
                    ToolbarIcon(if (scope == EditScope.ThisWeek) AppIcons.Skip else AppIcons.Delete,
                        if (scope == EditScope.ThisWeek) t("本周停课", "Skip this week") else t("删除课程", "Delete classes"), true) { deleteSelection() }
                    ToolbarIcon(AppIcons.Close, t("取消选择", "Clear selection"), true) { selection = emptySet() }
                }
                "term" -> ContextTip(
                    icon = AppIcons.DateRange,
                    text = t("设置开学日期后显示日期和当前周", "Set the term start to show dates and the current week"),
                    actionText = t("设置", "Set"),
                    onAction = { termPicker = true },
                )
                "other" -> ContextTip(
                    icon = if (week < state.currentWeek) AppIcons.Previous else AppIcons.Next,
                    text = t("正在查看第 $week 周", "Viewing week $week"),
                    actionText = t("回到本周", "This week"),
                    onAction = { TimetableRepository.backToCurrentWeek() },
                )
                "conflict" -> ContextTip(
                    warning = true,
                    icon = AppIcons.WarningAmber,
                    text = t("本周有 ${conflicts.size} 节课时间冲突（红点）", "${conflicts.size} classes overlap this week (red dot)"),
                )
                else -> Spacer(Modifier.height(0.dp))
            }
        }
        // ---- 主体：滑动翻周，切换周时左右过渡
        // 手势协程不随周次重组重建；边缘区域排除系统返回手势，避免翻周时被当成系统返回而退出。
        val gestureWeek by rememberUpdatedState(week)
        val gestureMaxWeek by rememberUpdatedState(state.maxWeek)
        Box(
            Modifier.weight(1f)
                .systemGestureExclusion()
                .pointerInput(Unit) {
                    var distance = 0f
                    detectHorizontalDragGestures(
                        onDragStart = { distance = 0f },
                        onDragEnd = {
                            if (kotlin.math.abs(distance) >= 64.dp.toPx()) {
                                val target = (gestureWeek + if (distance < 0) 1 else -1).coerceIn(1, gestureMaxWeek)
                                if (target != gestureWeek) TimetableRepository.selectWeek(target)
                            }
                        },
                    ) { change, delta ->
                        change.consume()
                        distance += delta
                    }
                },
        ) {
        AnimatedContent(
            targetState = Triple(week, view, columns.size),
            transitionSpec = {
                if (initialState.second != targetState.second) {
                    fadeIn(couiSpring(0.3f)) togetherWith fadeOut(tween(120, easing = SinOutEasing))
                } else {
                    (slideInHorizontally(couiSpring(0.36f, 0.08f)) { direction * it / 4 } + fadeIn(tween(200, easing = SinOutEasing))) togetherWith
                        (slideOutHorizontally(couiSpring(0.3f)) { -direction * it / 4 } + fadeOut(tween(140, easing = SinOutEasing)))
                }
            },
            modifier = Modifier.fillMaxSize(),
            label = "WeekTransition",
        ) { (shownWeek, shownView, _) ->
            if (shownView == BoardView.Day) {
                DayAgenda(state, shownWeek, columns, dayIndex.coerceIn(0, (columns.size - 1).coerceAtLeast(0)), { dayIndex = it },
                    onCourseTap = { detailKey = it.key }, modifier = Modifier.padding(top = 4.dp))
            } else Card(Modifier.fillMaxSize().padding(top = 4.dp, bottom = 8.dp), insideMargin = PaddingValues(start = 2.dp, end = 4.dp, bottom = 4.dp)) {
                DayHeader(state, shownWeek, columns)
                WeekGrid(
                    state = state, week = shownWeek, columns = columns, periods = periods, selection = selection, pending = pending,
                    copyModifier = ctrlHeld,
                    onCourseTap = { o ->
                        if (selection.isNotEmpty()) selection = if (o.key in selection) selection - o.key else selection + o.key
                        else detailKey = o.key
                    },
                    onCourseLongPress = { o -> selection = if (o.key in selection) selection - o.key else selection + o.key },
                    onMove = { o, day, start, copy ->
                        if (copy) applyEdit(t("复制《${o.course.name}》", "Copy ${o.course.name}")) { TimetableEdits.duplicate(it, o.key, shownWeek, day, start, scope) }
                        else applyEdit(t("移动《${o.course.name}》", "Move ${o.course.name}")) { TimetableEdits.move(it, o.key, shownWeek, day, start, scope) }
                        selection = emptySet()
                    },
                    onResize = { o, span ->
                        applyEdit(t("调整《${o.course.name}》节数", "Resize ${o.course.name}")) { TimetableEdits.resize(it, o.key, span, scope) }
                    },
                    onCreate = { day, start -> editor = EditorRequest(newCourse(timetable, day, start)) },
                    onPlace = { day, start ->
                        val p = pending ?: return@WeekGrid
                        val ok = if (p.copy) applyEdit(t("复制《${p.name}》", "Copy ${p.name}")) { TimetableEdits.duplicate(it, p.key, shownWeek, day, start, scope) }
                        else applyEdit(t("调课《${p.name}》", "Move ${p.name}")) { TimetableEdits.move(it, p.key, shownWeek, day, start, EditScope.ThisWeek) }
                        if (ok) pending = null
                    },
                    onRejected = { TimetableRepository.notify(rejectionText(it)) },
                    modifier = Modifier.weight(1f),
                )
            }
        }
        }
    }
    }

}


/** 新建课程的初始值：默认两节连上，教学周为整个学期。 */
private fun newCourse(timetable: Timetable?, day: Int, start: Int): Course {
    val periods = timetable?.periodCount ?: 10
    val weeks = (1..(timetable?.weekCount ?: 16).coerceAtLeast(16)).toList()
    return Course(name = "", dayOfWeek = day, startSlot = start, endSlot = (start + 1).coerceAtMost(maxOf(periods, start)), weeks = weeks, manual = true)
}

internal fun saveCourse(course: Course) {
    if (course.id.isBlank()) applyEdit(t("新建《${course.name}》", "Add ${course.name}")) { TimetableEdits.add(it, course) }
    else applyEdit(t("编辑《${course.name}》", "Edit ${course.name}")) { TimetableEdits.updateSeries(it, course, checkConflicts = false) }
}

@Composable
private fun ToolbarIcon(icon: androidx.compose.ui.graphics.vector.ImageVector, label: String, enabled: Boolean, onClick: () -> Unit) {
    IconButton(onClick = onClick, enabled = enabled, modifier = Modifier.size(40.dp)) {
        Icon(icon, label, Modifier.size(22.dp),
            tint = if (enabled) COUITheme.colorScheme.labelPrimary else COUITheme.colorScheme.disabledNeutral)
    }
}

@Composable
private fun ContextTip(
    text: String,
    icon: ImageVector,
    warning: Boolean = false,
    actionText: String? = null,
    onAction: (() -> Unit)? = null,
    onClose: (() -> Unit)? = null,
) {
    val colors = COUITheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier.fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(shape),
    ) {
        TopTips(
            text = text,
            visible = true,
            startIcon = {
                Icon(icon, null, Modifier.size(TopTipsDefaults.IconSize), tint = if (warning) colors.red else colors.labelPrimary)
            },
            actionText = actionText,
            onAction = onAction,
            onClose = onClose,
            cornerRadius = 22.dp,
            colors = TopTipsDefaults.topTipsColors(
                containerColor = when {
                    warning -> colors.containerRed
                    else -> colors.container4
                },
                contentColor = if (warning) colors.red else colors.labelSecondary,
                actionColor = colors.primary,
                actionContentColor = colors.onPrimary,
            ),
        )
    }
}

@Composable
private fun ContextBar(
    text: String,
    icon: ImageVector? = null,
    actions: @Composable () -> Unit,
) {
    val colors = COUITheme.colorScheme
    val shape = RoundedCornerShape(22.dp)
    Box(
        Modifier.fillMaxWidth()
            .padding(bottom = 8.dp)
            .clip(shape)
            .background(colors.container4),
    ) {
        Row(
            Modifier.fillMaxWidth().padding(start = 16.dp, end = 6.dp, top = 4.dp, bottom = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
        ) {
            if (icon != null) {
                Icon(icon, null, Modifier.size(20.dp), tint = colors.labelPrimary)
                Spacer(Modifier.width(10.dp))
            }
            Text(
                text,
                style = COUITheme.textStyles.bodyM,
                color = colors.labelPrimary,
                modifier = Modifier.weight(1f).padding(top = 8.dp, bottom = 8.dp, end = 4.dp),
            )
            actions()
        }
    }
}

@Composable
private fun DayHeader(state: AppState, week: Int, columns: List<BoardColumn>) {
    val colors = COUITheme.colorScheme
    Row(Modifier.fillMaxWidth().padding(vertical = 8.dp)) {
        Spacer(Modifier.width(GutterWidth))
        columns.forEach { column ->
            val date = column.date
            val today = date == LocalDate.now()
            val holiday = date?.let(state::holidayOn)
            val makeup = date?.let { state.makeupLabelFor(it, week) }
            Column(Modifier.weight(1f), horizontalAlignment = Alignment.CenterHorizontally) {
                Box(Modifier.size(28.dp).then(if (today) Modifier.background(colors.primary, RoundedCornerShape(14.dp)) else Modifier), contentAlignment = Alignment.Center) {
                    Text(weekdayShortName(column.day), style = COUITheme.textStyles.buttonM, color = if (today) colors.onPrimary else colors.labelPrimary)
                }
                date?.let { Text("${it.monthValue}/${it.dayOfMonth}", fontSize = 11.sp, color = if (today) colors.primary else colors.labelSecondaryVariant) }
                if (holiday != null) Text(makeup ?: if (holiday.isOffDay) t("休", "Off") else t("班", "Work"), fontSize = 10.sp, color = colors.primary)
            }
        }
    }
}
