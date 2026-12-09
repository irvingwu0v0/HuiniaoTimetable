package com.irvingwu.huiniaotable.ui.timetable

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.irvingwu.huiniaotable.data.AppState
import com.irvingwu.huiniaotable.data.ClassTimes
import com.irvingwu.huiniaotable.data.Occurrence
import com.irvingwu.huiniaotable.data.weekdayShortName
import com.irvingwu.huiniaotable.t
import com.irvingwu.huiniaotable.ui.theme.LocalUiPrefs
import com.irvingwu.huiniaotable.ui.theme.rememberCoursePalette
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.Chip
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.theme.COUITheme
import java.time.LocalDate
import java.time.LocalTime

/** 日视图：按时间顺序列出一天的课，今天会标出「正在上课」和「下一节」。 */
@Composable
internal fun DayAgenda(
    state: AppState,
    week: Int,
    columns: List<BoardColumn>,
    selected: Int,
    onSelect: (Int) -> Unit,
    onCourseTap: (Occurrence) -> Unit,
    modifier: Modifier = Modifier,
) {
    val colors = COUITheme.colorScheme
    val prefs = LocalUiPrefs.current
    val palette = rememberCoursePalette()
    val column = columns.getOrNull(selected) ?: return
    val occurrences = if (column.offDay) emptyList() else state.occurrencesInWeek(week).filter { it.day == column.displayDay }
    val today = column.date == LocalDate.now()
    val now = LocalTime.now().let { it.hour * 60 + it.minute }
    fun minutes(o: Occurrence): Pair<Int, Int>? {
        val scheme = ClassTimes.periods(state.schemeFor(o.course))
        val s = scheme.getOrNull(o.startSlot - 1)?.start?.let(ClassTimes::parseTimeToMinutes) ?: return null
        val e = scheme.getOrNull(o.endSlot - 1)?.end?.let(ClassTimes::parseTimeToMinutes) ?: return null
        return s to e
    }
    val current = if (today) occurrences.firstOrNull { o -> minutes(o)?.let { now in it.first until it.second } == true } else null
    val next = if (today) occurrences.firstOrNull { o -> minutes(o)?.let { it.first > now } == true } else null

    Column(modifier.fillMaxSize()) {
        Row(Modifier.fillMaxWidth().padding(bottom = 8.dp), horizontalArrangement = Arrangement.spacedBy(4.dp)) {
            columns.forEachIndexed { index, c ->
                val isSelected = index == selected
                Chip(
                    selected = isSelected,
                    onClick = { onSelect(index) },
                    label = c.date?.let { "${weekdayShortName(c.day)} ${it.dayOfMonth}" } ?: weekdayShortName(c.day),
                    modifier = Modifier.weight(1f),
                    minWidth = 0.dp,
                    insideMargin = PaddingValues(horizontal = 4.dp),
                )
            }
        }
        if (occurrences.isEmpty()) {
            Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                Text(
                    column.date?.let(state::holidayOn)?.name?.takeIf { column.offDay } ?: t("这天没有课", "No classes this day"),
                    color = colors.labelSecondaryVariant,
                )
            }
            return@Column
        }
        if (today && current == null && next == null) {
            Text(t("今天的课已全部结束", "All classes are done for today"), style = COUITheme.textStyles.bodyS, color = colors.labelSecondaryVariant,
                modifier = Modifier.padding(bottom = 6.dp))
        }
        LazyColumn(Modifier.fillMaxSize().testTag("day_agenda"), contentPadding = PaddingValues(bottom = 24.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
            items(occurrences, key = { it.key.toString() }) { o ->
                val tint = palette.forCourse(o.course)
                val range = minutes(o)
                val time = range?.let { (s, e) -> "${prefs.timeFormat.format(hhmm(s))} – ${prefs.timeFormat.format(hhmm(e))}" }
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    cornerRadius = 14.dp,
                    insideMargin = PaddingValues(12.dp),
                    onClick = { onCourseTap(o) },
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Spacer(Modifier.width(5.dp).height(44.dp).background(tint.accent, RoundedCornerShape(3.dp)))
                        Column(Modifier.weight(1f).padding(start = 12.dp)) {
                            Text(o.course.name, fontWeight = FontWeight.SemiBold, fontSize = 16.sp)
                            Text(listOfNotNull(time ?: t("第${o.startSlot}-${o.endSlot}节", "Periods ${o.startSlot}–${o.endSlot}"), o.course.room,
                                o.course.teacher.takeIf { prefs.showTeacher }).joinToString(" · "), style = COUITheme.textStyles.bodyS, color = colors.labelSecondaryVariant)
                        }
                        val badge = when (o) {
                            current -> t("上课中", "Now")
                            next -> t("下一节", "Next")
                            else -> null
                        }
                        badge?.let {
                            Text(it, fontSize = 12.sp, color = colors.onPrimary, modifier = Modifier.clip(RoundedCornerShape(8.dp))
                                .background(colors.primary).padding(horizontal = 8.dp, vertical = 3.dp))
                        }
                        if (o.moved) Spacer(Modifier.padding(start = 6.dp).size(6.dp).background(tint.accent, RoundedCornerShape(3.dp)))
                    }
                }
            }
        }
    }
}

private fun hhmm(minutes: Int) = "%02d:%02d".format(minutes / 60, minutes % 60)
