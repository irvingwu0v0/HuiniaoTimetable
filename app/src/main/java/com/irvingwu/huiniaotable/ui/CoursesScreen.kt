package com.irvingwu.huiniaotable.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.irvingwu.huiniaotable.data.AppState
import com.irvingwu.huiniaotable.data.Course
import com.irvingwu.huiniaotable.data.TimetableEdits
import com.irvingwu.huiniaotable.data.weekdayName
import com.irvingwu.huiniaotable.t
import com.irvingwu.huiniaotable.ui.components.HuiniaoPageList
import com.irvingwu.huiniaotable.ui.components.HuiniaoPageScope
import com.irvingwu.huiniaotable.ui.components.HuiniaoPageScaffold
import com.irvingwu.huiniaotable.ui.components.HuiniaoTopBarStyle
import com.irvingwu.huiniaotable.ui.icons.AppIcons
import com.irvingwu.huiniaotable.ui.theme.rememberCoursePalette
import com.irvingwu.huiniaotable.ui.timetable.ConfirmDialog
import com.irvingwu.huiniaotable.ui.timetable.CourseEditorSheet
import com.irvingwu.huiniaotable.ui.timetable.EditorRequest
import com.irvingwu.huiniaotable.ui.timetable.applyEdit
import com.irvingwu.huiniaotable.ui.timetable.saveCourse
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.TextButton
import io.github.suqi8.coui.kmp.basic.TopAppBarSearchBar
import io.github.suqi8.coui.kmp.basic.rememberTopAppBarSearchState
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.PreferenceCategory

/** 课程页：搜索（课程名 / 教师 / 教室）、按星期分组、手动添加与编辑、撤销全部调课。 */
@Composable
fun CoursesContent(
    state: AppState,
    onRefresh: () -> Unit,
) {
    val timetable = state.timetable
    var editor by remember { mutableStateOf<EditorRequest?>(null) }
    var query by rememberSaveable { mutableStateOf("") }
    var searching by rememberSaveable { mutableStateOf(false) }
    var confirmReset by remember { mutableStateOf(false) }
    val schedule = timetable?.schedule
    if (timetable == null || schedule == null || (schedule.courses.isEmpty() && schedule.unscheduled.isEmpty())) {
        HuiniaoPageScaffold(
            title = t("课程", "Courses"),
            topBarStyle = HuiniaoTopBarStyle.Large,
            overlayContent = {
                timetable?.let { CourseEditorSheet(it, editor, onDismiss = { editor = null }, onSave = ::saveCourse) }
            },
        ) { scope ->
            EmptySchedulePlaceholder(
                scope = scope,
                hasData = false,
                onImport = onRefresh,
                onCreate = { editor = EditorRequest(blankCourse()) },
            )
        }
        return
    }
    val palette = rememberCoursePalette()
    val needle = query.trim()
    val matches = remember(schedule, needle) {
        schedule.courses.filter { c ->
            needle.isEmpty() || listOfNotNull(c.name, c.teacher, c.room, c.classLabel).any { it.contains(needle, ignoreCase = true) }
        }.sortedWith(compareBy({ it.dayOfWeek }, { it.startSlot }))
    }
    val days = remember(matches) { matches.groupBy { it.dayOfWeek }.toSortedMap() }
    val unscheduled = schedule.unscheduled.filter { needle.isEmpty() || it.name.contains(needle, ignoreCase = true) }
    val searchState = rememberTopAppBarSearchState(active = searching)

    HuiniaoPageScaffold(
        title = t("课程", "Courses"),
        subtitle = t("${schedule.courses.size} 门课程", "${schedule.courses.size} classes"),
        topBarStyle = HuiniaoTopBarStyle.Large,
        searchState = searchState,
        actions = {
            IconButton(onClick = { editor = EditorRequest(blankCourse(timetable.weekCount)) }) {
                Icon(AppIcons.Add, t("添加课程", "Add class"))
            }
        },
        topBarBottomContent = {
            TopAppBarSearchBar(
                query = query,
                onQueryChange = { query = it },
                expanded = searching,
                onExpandedChange = { active ->
                    searching = active
                    if (!active) query = ""
                },
                cancelText = t("取消", "Cancel"),
                label = t("搜索课程、教师或教室", "Search classes, instructors, rooms"),
            )
        },
        overlayContent = {
            CourseEditorSheet(
                timetable, editor,
                onDismiss = { editor = null },
                onSave = ::saveCourse,
                onDelete = { course ->
                    applyEdit(t("删除《${course.name}》", "Delete ${course.name}")) { TimetableEdits.delete(it, listOf(course.id)) }
                },
            )
            ConfirmDialog(
                show = confirmReset,
                title = t("撤销全部调课？", "Reset all moves?"),
                message = t("所有课程恢复教务原始安排（停课和调课记录都会清除），可以撤销。", "Every class returns to its original slot. You can undo this."),
                confirm = t("恢复", "Reset"),
                onConfirm = {
                    confirmReset = false
                    applyEdit(t("撤销全部调课", "Reset all moves")) { TimetableEdits.resetAll(it) }
                },
                onDismiss = { confirmReset = false },
            )
        },
    ) { scope ->
        HuiniaoPageList(scope = scope, modifier = Modifier.testTag("courses_list")) {
            courseGroups(scope, days, palette, onEdit = { editor = EditorRequest(it) })
            if (unscheduled.isNotEmpty()) {
                item(key = "unscheduled") {
                    PreferenceCategory(title = t("无课表课程 · ${unscheduled.size} 门", "Unscheduled · ${unscheduled.size}"))
                    Card(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                        CardListGroup {
                            unscheduled.forEachIndexed { index, course ->
                                item(key = course.code ?: "$index-${course.name}") {
                                    ArrowPreference(
                                        title = course.name,
                                        summary = listOfNotNull(
                                            course.teacher, course.classLabel, course.code,
                                            course.weeks, course.category, course.attribute,
                                        ).joinToString(" · "),
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item(key = "add") {
                TextButton(
                    text = t("添加课程", "Add class"),
                    onClick = { editor = EditorRequest(blankCourse(timetable.weekCount)) },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).testTag("add_course"),
                )
            }
            if (state.movedCourseCount > 0) item(key = "reset") {
                TextButton(
                    text = t("撤销全部调课", "Reset all moves"),
                    onClick = { confirmReset = true },
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                )
            }
        }
    }
}

private fun LazyListScope.courseGroups(
    scope: HuiniaoPageScope,
    days: Map<Int, List<Course>>,
    palette: com.irvingwu.huiniaotable.ui.theme.CoursePalette,
    onEdit: (Course) -> Unit,
) {
    days.forEach { (day, courses) ->
        item(key = "day$day") {
            PreferenceCategory(title = weekdayName(day))
            Card(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                CardListGroup {
                    courses.forEach { course ->
                        val summary = listOfNotNull(
                            course.slotText, course.room, course.weekText, course.attribute,
                        ).joinToString(" · ")
                        item(key = course.id) {
                            ArrowPreference(
                                title = course.name,
                                summary = summary,
                                startAction = {
                                    Spacer(
                                        Modifier.size(5.dp, 30.dp)
                                            .background(palette.forCourse(course).accent, RoundedCornerShape(3.dp)),
                                    )
                                },
                                onClick = { onEdit(course) },
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun blankCourse(weekCount: Int = 16) =
    Course(name = "", dayOfWeek = 1, startSlot = 1, endSlot = 2, weeks = (1..weekCount.coerceAtLeast(16)).toList(), manual = true)
