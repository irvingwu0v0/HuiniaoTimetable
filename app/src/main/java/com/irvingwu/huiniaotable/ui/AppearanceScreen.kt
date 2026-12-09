package com.irvingwu.huiniaotable.ui

import android.os.Build
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.irvingwu.huiniaotable.data.ACCENT_PRESETS
import com.irvingwu.huiniaotable.data.BoardView
import com.irvingwu.huiniaotable.data.CardStyle
import com.irvingwu.huiniaotable.data.Course
import com.irvingwu.huiniaotable.data.Density
import com.irvingwu.huiniaotable.data.EditScope
import com.irvingwu.huiniaotable.data.Occurrence
import com.irvingwu.huiniaotable.data.ThemeMode
import com.irvingwu.huiniaotable.data.TimeFormat
import com.irvingwu.huiniaotable.data.UiPrefs
import com.irvingwu.huiniaotable.data.WeekendMode
import com.irvingwu.huiniaotable.t
import com.irvingwu.huiniaotable.ui.components.HuiniaoPageList
import com.irvingwu.huiniaotable.ui.components.HuiniaoPageScaffold
import com.irvingwu.huiniaotable.ui.components.HuiniaoTopBarStyle
import com.irvingwu.huiniaotable.ui.theme.rememberCoursePalette
import com.irvingwu.huiniaotable.ui.timetable.CourseCard
import io.github.suqi8.coui.kmp.basic.BasicComponent
import io.github.suqi8.coui.kmp.basic.Card
import io.github.suqi8.coui.kmp.basic.CardListGroup
import io.github.suqi8.coui.kmp.basic.CardListGroupScope
import io.github.suqi8.coui.kmp.basic.ColorSwatchPicker
import io.github.suqi8.coui.kmp.basic.SegmentButton
import io.github.suqi8.coui.kmp.basic.TextButton
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.preference.SwitchPreference

/** 外观与课表显示：所有修改即时生效，可一键恢复默认。 */
@Composable
fun AppearanceScreen(prefs: UiPrefs, onChange: ((UiPrefs) -> UiPrefs) -> Unit, onReset: () -> Unit, onBack: () -> Unit) {
    HuiniaoPageScaffold(
        title = t("外观与显示", "Appearance"),
        onBack = onBack,
        topBarStyle = HuiniaoTopBarStyle.Large,
    ) { scope ->
        HuiniaoPageList(scope = scope, modifier = Modifier.testTag("appearance_list")) {
            item(key = "preview") {
                Card(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) { Preview(prefs) }
            }
            appearanceGroup("theme", t("主题", "Theme")) {
                item(key = "theme_mode") {
                    ChoicePreference(t("主题模式", "Theme mode"), ThemeMode.entries.map { it.label }, ThemeMode.entries.indexOf(prefs.themeMode)) {
                        onChange { copy -> copy.copy(themeMode = ThemeMode.entries[it]) }
                    }
                }
                val canDynamic = Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
                item(key = "dynamic") {
                    SwitchPreference(
                        checked = prefs.dynamicColor && canDynamic,
                        enabled = canDynamic,
                        onCheckedChange = { v -> onChange { it.copy(dynamicColor = v) } },
                        title = t("壁纸取色", "Wallpaper colours"),
                        summary = if (canDynamic) t("关闭后使用下方强调色", "Turn off to use an accent colour below") else t("需要 Android 12 及以上", "Requires Android 12+"),
                    )
                }
                item(key = "accent") {
                    AccentRow(prefs.accent, enabled = !(prefs.dynamicColor && canDynamic)) { v -> onChange { it.copy(accent = v) } }
                }
            }
            appearanceGroup("text", t("文字大小", "Text size")) {
                item(key = "scale") {
                    ChoicePreference(
                        t("字号", "Text size"),
                        UiPrefs.TEXT_SCALES.map { s ->
                            when (s) {
                                0.85f -> t("小", "S")
                                1f -> t("标准", "M")
                                1.15f -> t("大", "L")
                                else -> t("特大", "XL")
                            }
                        },
                        UiPrefs.TEXT_SCALES.indexOf(UiPrefs.TEXT_SCALES.minBy { kotlin.math.abs(it - prefs.textScale) }),
                    ) { v -> onChange { it.copy(textScale = UiPrefs.TEXT_SCALES[v]) } }
                }
            }
            appearanceGroup("timetable", t("课表", "Timetable")) {
                item(key = "density") {
                    ChoicePreference(t("行高", "Row height"), Density.entries.map { it.label }, Density.entries.indexOf(prefs.density)) {
                        onChange { copy -> copy.copy(density = Density.entries[it]) }
                    }
                }
                item(key = "card_style") {
                    ChoicePreference(t("课程卡片", "Class cards"), CardStyle.entries.map { it.label }, CardStyle.entries.indexOf(prefs.cardStyle)) {
                        onChange { copy -> copy.copy(cardStyle = CardStyle.entries[it]) }
                    }
                }
                item(key = "default_view") {
                    ChoicePreference(t("默认视图", "Default view"), BoardView.entries.map { it.label }, BoardView.entries.indexOf(prefs.defaultView)) {
                        onChange { copy -> copy.copy(defaultView = BoardView.entries[it]) }
                    }
                }
                item(key = "weekend") {
                    ChoicePreference(t("周末", "Weekend"), WeekendMode.entries.map { it.label }, WeekendMode.entries.indexOf(prefs.weekendMode)) {
                        onChange { copy -> copy.copy(weekendMode = WeekendMode.entries[it]) }
                    }
                }
                item(key = "time_format") {
                    ChoicePreference(t("时间格式", "Time format"), TimeFormat.entries.map { it.label }, TimeFormat.entries.indexOf(prefs.timeFormat)) {
                        onChange { copy -> copy.copy(timeFormat = TimeFormat.entries[it]) }
                    }
                }
                item(key = "show_room") {
                    SwitchPreference(prefs.showRoom, { v -> onChange { it.copy(showRoom = v) } }, t("卡片显示教室", "Show room on cards"))
                }
                item(key = "show_teacher") {
                    SwitchPreference(prefs.showTeacher, { v -> onChange { it.copy(showTeacher = v) } }, t("卡片显示教师", "Show instructor on cards"))
                }
                item(key = "show_times") {
                    SwitchPreference(prefs.showPeriodTimes, { v -> onChange { it.copy(showPeriodTimes = v) } }, t("显示每节开始时间", "Show period start times"))
                }
                item(key = "hide_last_two") {
                    SwitchPreference(prefs.hideLastTwo, { v -> onChange { it.copy(hideLastTwo = v) } }, t("隐藏最后两节", "Hide last two periods"))
                }
            }
            appearanceGroup("effects", t("效果", "Effects")) {
                item(key = "blur") {
                    SwitchPreference(
                        checked = prefs.materialBlur,
                        onCheckedChange = { v -> onChange { it.copy(materialBlur = v) } },
                        title = t("COUI 材质模糊", "COUI material blur"),
                        summary = t("标题栏、悬浮底栏和弹层使用 ColorOS 17 背景模糊", "Blur the top bar, floating bar and panels with ColorOS 17 material"),
                    )
                }
                item(key = "squircle") {
                    SwitchPreference(
                        checked = prefs.squircle,
                        enabled = Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU,
                        onCheckedChange = { v -> onChange { it.copy(squircle = v) } },
                        title = t("超椭圆圆角", "Squircle corners"),
                        summary = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                            t("卡片、按钮与弹层使用 COUI 连续曲率圆角", "Draw cards, buttons and panels with COUI continuous-curvature corners")
                        } else {
                            t("需要 Android 13 及以上", "Requires Android 13+")
                        },
                    )
                }
                item(key = "haptic") {
                    SwitchPreference(
                        checked = prefs.scrollHaptic,
                        onCheckedChange = { v -> onChange { it.copy(scrollHaptic = v) } },
                        title = t("滚动边缘震感", "Scroll edge haptics"),
                        summary = t("列表滑到边缘时给出 COUI 触觉反馈", "Give COUI haptic feedback when a list reaches its edge"),
                    )
                }
            }
            appearanceGroup("editing", t("编辑", "Editing")) {
                item(key = "scope") {
                    ChoicePreference(
                        t("拖动、调整节数和批量删除作用于", "Dragging, resizing and batch delete apply to"),
                        EditScope.entries.map { if (it == EditScope.ThisWeek) t("仅本周", "This week") else t("每周", "Every week") },
                        EditScope.entries.indexOf(prefs.editScope),
                    ) { v -> onChange { it.copy(editScope = EditScope.entries[v]) } }
                }
            }
            item(key = "reset") {
                TextButton(
                    text = t("恢复默认外观", "Reset to defaults"),
                    onClick = onReset,
                    modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(top = 16.dp),
                )
            }
        }
    }
}

private fun LazyListScope.appearanceGroup(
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
private fun ChoicePreference(label: String, options: List<String>, selectedIndex: Int, onSelect: (Int) -> Unit) {
    BasicComponent(
        title = label,
        bottomAction = {
            SegmentButton(
                items = options,
                selectedIndex = selectedIndex.coerceAtLeast(0),
                onSelectedIndexChange = onSelect,
                modifier = Modifier.fillMaxWidth().padding(top = 8.dp),
            )
        },
    )
}

@Composable
private fun AccentRow(current: Long, enabled: Boolean, onPick: (Long) -> Unit) {
    val swatches = remember {
        ACCENT_PRESETS.map { argb -> Color(argb.toInt()) }
    }
    Box(Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 12.dp)) {
        ColorSwatchPicker(
            colors = swatches,
            selectedIndex = ACCENT_PRESETS.indexOf(current),
            onSwatchSelected = { index -> if (enabled) onPick(ACCENT_PRESETS[index]) },
            enabled = enabled,
            modifier = Modifier.fillMaxWidth().horizontalScroll(rememberScrollState()),
        )
    }
}

/** 即时预览：用当前设置渲染两张课程卡片。 */
@Composable
private fun Preview(prefs: UiPrefs) {
    val palette = rememberCoursePalette()
    val samples = listOf(
        Course(t("高等数学", "Calculus"), teacher = t("王老师", "Dr. Wang"), room = "A-301", startSlot = 1, endSlot = 2, id = "p1"),
        Course(t("大学英语", "English"), teacher = t("李老师", "Ms. Li"), room = "B-210", startSlot = 3, endSlot = 4, id = "p2"),
    )
    Row(Modifier.padding(PaddingValues(12.dp)), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        samples.forEach { course ->
            val height = prefs.density.rowHeightDp.dp * 2
            Box(Modifier.weight(1f).height(height)) {
                CourseCard(
                    Occurrence(course, 1, 1, 1, course.startSlot, course.endSlot, false),
                    palette.forCourse(course),
                    prefs.cardStyle,
                    selected = false,
                    conflict = false,
                    height = height,
                    showRoom = prefs.showRoom,
                    showTeacher = prefs.showTeacher,
                )
            }
        }
    }
}
