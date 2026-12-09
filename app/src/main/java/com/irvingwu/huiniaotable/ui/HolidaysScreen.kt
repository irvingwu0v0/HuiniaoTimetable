package com.irvingwu.huiniaotable.ui

import com.irvingwu.huiniaotable.ui.components.HuiniaoPageList
import com.irvingwu.huiniaotable.ui.components.HuiniaoPageScaffold
import com.irvingwu.huiniaotable.ui.components.HuiniaoTopBarStyle
import com.irvingwu.huiniaotable.ui.icons.AppIcons
import io.github.suqi8.coui.kmp.basic.*
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.preference.OverlayDropdownPreference

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import com.irvingwu.huiniaotable.data.HolidayRegion
import com.irvingwu.huiniaotable.data.HolidaySource
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.irvingwu.huiniaotable.data.AppState
import com.irvingwu.huiniaotable.data.HolidayDay
import com.irvingwu.huiniaotable.data.MakeupGuesser
import com.irvingwu.huiniaotable.data.WeekendMode
import com.irvingwu.huiniaotable.t
import com.irvingwu.huiniaotable.ui.components.HuiniaoDialog
import com.irvingwu.huiniaotable.data.holidayPeriods

import java.time.Instant
import java.time.LocalDate
import java.time.ZoneId
import java.time.format.DateTimeFormatter

private val dateFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd")
private val timeFormatter: DateTimeFormatter = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm")

/**
 * 节假日与调休编排独立配置页面。
 *
 * 核心能力：
 * 1. 周末列展示策略（智能判定 / 完整周期 / 仅工作日）；
 * 2. 法定节假日数据同步与状态展示；
 * 3. 调休补课星期独立校准；
 * 4. 自定义休假与调休教学日添加与删除。
 */
@Composable
fun HolidaysScreen(
    state: AppState,
    onBack: () -> Unit,
    onSelectWeekendMode: (WeekendMode) -> Unit,
    onSelectHolidayRegion: (HolidayRegion) -> Unit,
    onSelectHolidaySource: (HolidaySource) -> Unit,
    onSetHolidayCustomMirror: (String) -> Unit = {},
    onRefreshHolidays: () -> Unit,
    onAddHolidayOverride: (LocalDate, String, Boolean) -> Unit,
    onRemoveHolidayOverride: (LocalDate) -> Unit,
    onSetMakeup: (LocalDate, Int) -> Unit,
    onClearMakeup: (LocalDate) -> Unit,
) {
    BackHandler(onBack = onBack)

    var activeMakeupDay by remember { mutableStateOf<HolidayDay?>(null) }
    var showOverrideDatePicker by remember { mutableStateOf(false) }
    var showOverrideDialog by remember { mutableStateOf(false) }
    var overrideDate by remember { mutableStateOf<LocalDate?>(null) }
    var showCustomMirrorDialog by remember { mutableStateOf(false) }
    var showSourceDropdown by remember { mutableStateOf(false) }

    val festivalSchedules = remember(state.holidays) { holidayPeriods(state.holidays?.days?.values.orEmpty()) }

    HuiniaoPageScaffold(
        title = t("节假日与调休", "Holidays & makeup days"),
        onBack = onBack,
        topBarStyle = HuiniaoTopBarStyle.Large,
        overlayContent = {
            activeMakeupDay?.let { day ->
                val currentSelected = state.makeupMap[day.date] ?: 0
                MakeupDayDialog(
                    date = day.date,
                    currentTarget = currentSelected,
                    isOverridden = state.makeupOverrides.containsKey(day.date),
                    onSelectWeekday = { weekday ->
                        onSetMakeup(day.date, weekday)
                        activeMakeupDay = null
                    },
                    onRest = {
                        onSetMakeup(day.date, 0)
                        activeMakeupDay = null
                    },
                    onRestore = {
                        onClearMakeup(day.date)
                        activeMakeupDay = null
                    },
                    onDismiss = { activeMakeupDay = null },
                )
            }

            if (showOverrideDatePicker && overrideDate != null) {
                PickDateDialog(
                    title = t("选取日期", "Select date"),
                    current = overrideDate,
                    onDismiss = {
                        overrideDate = null
                        showOverrideDatePicker = false
                    },
                    onConfirm = {
                        overrideDate = it
                        showOverrideDatePicker = false
                        showOverrideDialog = true
                    },
                )
            }

            if (showCustomMirrorDialog) {
                CustomMirrorDialog(
                    initialValue = state.holidayCustomMirror,
                    onDismiss = { showCustomMirrorDialog = false },
                    onConfirm = { url ->
                        showCustomMirrorDialog = false
                        onSetHolidayCustomMirror(url)
                    },
                )
            }

            if (showSourceDropdown) {
                SingleChoiceDialog(
                    title = t("数据同步源", "Data source"),
                    items = HolidaySource.entries,
                    selectedItem = state.holidaySource,
                    itemTitle = { it.displayName },
                    itemSubtitle = { it.description },
                    onItemSelected = { source ->
                        showSourceDropdown = false
                        if (source == HolidaySource.CUSTOM) showCustomMirrorDialog = true
                        else onSelectHolidaySource(source)
                    },
                    onDismissRequest = { showSourceDropdown = false },
                )
            }

            if (showOverrideDialog && overrideDate != null) {
                CustomHolidayDialog(
                    date = overrideDate!!,
                    onDismiss = {
                        showOverrideDialog = false
                        overrideDate = null
                    },
                    onConfirm = { name, isOffDay ->
                        onAddHolidayOverride(overrideDate!!, name, isOffDay)
                        showOverrideDialog = false
                        overrideDate = null
                    },
                )
            }
        },
    ) { scope ->
        HuiniaoPageList(scope = scope) {
            // ---- 周末展示策略 ----
            item(key = "weekend") {
                PreferenceCategory(title = t("周末展示", "Weekend"))
                Card(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                    CardListGroup {
                        item(key = "weekend_mode") {
                            val modes = listOf(
                                WeekendMode.Auto to t("智能判定", "Smart"),
                                WeekendMode.Always to t("完整周期", "Full week"),
                                WeekendMode.Hide to t("仅工作日", "Weekdays"),
                            )
                            BasicComponent(
                                title = t("周末列展示模式", "Weekend display"),
                                summary = when (state.weekendMode) {
                                    WeekendMode.Auto -> t("按排课与调休智能显示周末", "Show weekends when classes or makeup days require it")
                                    WeekendMode.Always -> t("固定展示周一至周日全周期", "Always show Monday through Sunday")
                                    WeekendMode.Hide -> t("固定仅展示工作日", "Always show weekdays only")
                                },
                                startAction = { PreferenceIcon(AppIcons.ViewWeek) },
                                bottomAction = {
                                    SegmentButton(
                                        items = modes.map { it.second },
                                        selectedIndex = modes.indexOfFirst { it.first == state.weekendMode }.coerceAtLeast(0),
                                        onSelectedIndexChange = { onSelectWeekendMode(modes[it].first) },
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    )
                                },
                            )
                        }
                    }
                }
            }

            // ---- 法定节假日数据服务 ----
            item(key = "services") {
                PreferenceCategory(title = t("节假日数据", "Holiday data"))
                Card(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                    CardListGroup {
                        item(key = "region") {
                            OverlayDropdownPreference(
                                items = HolidayRegion.entries.map { it.displayName },
                                selectedIndex = HolidayRegion.entries.indexOf(state.holidayRegion).coerceAtLeast(0),
                                title = t("选择放假方案", "Holiday schedule"),
                                summary = t("按地区加载法定节假日与调休安排", "Load the official holidays and makeup days for your region"),
                                startAction = { PreferenceIcon(AppIcons.Place) },
                                onSelectedIndexChange = { onSelectHolidayRegion(HolidayRegion.entries[it]) },
                            )
                        }
                        item(key = "source") {
                            ArrowPreference(
                                title = t("数据同步源", "Data source"),
                                summary = if (state.holidaySource == HolidaySource.CUSTOM && state.holidayCustomMirror.isNotBlank()) {
                                    t("自定义镜像 · ${state.holidaySource.displayName}", "Custom mirror · ${state.holidaySource.displayName}")
                                } else {
                                    "${state.holidaySource.displayName} · ${state.holidaySource.description}"
                                },
                                startAction = { PreferenceIcon(AppIcons.Dns) },
                                onClick = { showSourceDropdown = true },
                            )
                        }
                        item(key = "sync") {
                            ArrowPreference(
                                title = t("同步节假日", "Sync holidays"),
                                summary = formatTime(state.holidayFetchedAt),
                                startAction = { PreferenceIcon(AppIcons.Sync) },
                                onClick = onRefreshHolidays,
                            )
                        }
                    }
                }
            }

            // ---- 法定节假日与调休安排（按节日小标题分割） ----
            festivalSchedules.forEach { festival ->
                item(key = "${festival.name}@${festival.start}") {
                    val badge = listOfNotNull(
                        t("放假 ${festival.offDays.size} 天", "${festival.offDays.size} days off"),
                        if (festival.makeupDays.isNotEmpty()) t("调休 ${festival.makeupDays.size} 天", "${festival.makeupDays.size} makeup") else null,
                    ).joinToString(" · ")
                    PreferenceCategory(
                        title = festival.name,
                        titleIcon = {
                            Icon(
                                imageVector = AppIcons.DateRange,
                                contentDescription = null,
                                tint = COUITheme.colorScheme.primary,
                                modifier = Modifier.size(18.dp),
                            )
                        },
                        titleBadge = badge,
                    )
                    Card(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                        CardListGroup {
                            if (festival.offDays.isNotEmpty()) {
                                val first = festival.start
                                val last = festival.end
                                val dateSpan = if (first == last) first.format(dateFormatter)
                                else "${first.format(dateFormatter)} ~ ${last.format(dateFormatter)}"
                                item(key = "off") {
                                    BasicComponent(
                                        title = t("放假安排", "Holiday"),
                                        summary = t("$dateSpan · 全天停课放假", "$dateSpan · no classes"),
                                        startAction = { PreferenceIcon(AppIcons.HolidayVillage) },
                                    )
                                }
                            }
                            if (festival.makeupDays.isNotEmpty()) {
                                item(key = "makeup_title") {
                                    BasicComponent(
                                        title = t("调休补课", "Makeup classes"),
                                        summary = t("轻触日期可校准执行哪一天的课表", "Tap a date to choose which weekday's timetable it follows"),
                                        startAction = { PreferenceIcon(AppIcons.EditCalendar) },
                                    )
                                }
                                festival.makeupDays.forEach { day ->
                                    val weekday = MakeupGuesser.weekdayLabel(day.date.dayOfWeek.value)
                                    val currentTarget = state.makeupMap[day.date]
                                    val isOverridden = state.makeupOverrides.containsKey(day.date)
                                    item(key = "makeup-${day.date}") {
                                        ArrowPreference(
                                            title = "${day.date.format(dateFormatter)} ($weekday)",
                                            summary = when (currentTarget) {
                                                null, 0 -> t("调休上班 · 不执行补课", "Workday · no makeup classes")
                                                else -> t(
                                                    "调休补课 · 执行 ${MakeupGuesser.weekdayLabel(currentTarget)} 课表",
                                                    "Makeup classes · follow the ${MakeupGuesser.weekdayLabel(currentTarget)} timetable",
                                                )
                                            },
                                            startAction = { PreferenceIcon(AppIcons.Schedule) },
                                            endActions = {
                                                Text(
                                                    text = when (currentTarget) {
                                                        null, 0 -> t("不补课", "No makeup")
                                                        else -> t("补${MakeupGuesser.weekdayLabel(currentTarget)}", "Makeup ${MakeupGuesser.weekdayLabel(currentTarget)}")
                                                    },
                                                    style = COUITheme.textStyles.caption,
                                                    fontWeight = FontWeight.Medium,
                                                    color = if (isOverridden) COUITheme.colorScheme.primary else COUITheme.colorScheme.labelSecondary,
                                                )
                                            },
                                            onClick = { activeMakeupDay = day },
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            }

            // ---- 自定义节假日与特殊调休 ----
            item(key = "custom") {
                PreferenceCategory(title = t("自定义安排", "Custom days"))
                Card(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                    CardListGroup {
                        item(key = "add_custom") {
                            ArrowPreference(
                                title = t("添加自定义安排", "Add custom day"),
                                summary = t("校级调休或个性化放假", "School-specific holiday or makeup day"),
                                startAction = { PreferenceIcon(AppIcons.Add) },
                                onClick = {
                                    overrideDate = LocalDate.now()
                                    showOverrideDatePicker = true
                                },
                            )
                        }
                        if (state.holidayOverrides.isEmpty()) {
                            item(key = "empty") {
                                BasicComponent(
                                    title = t("暂无自定义节假日", "No custom days"),
                                    summary = t("系统完全依据法定公共假期运行", "The app follows the official public holiday schedule"),
                                    startAction = { PreferenceIcon(AppIcons.Info) },
                                )
                            }
                        } else {
                            state.holidayOverrides.forEach { override ->
                                item(key = "override-${override.date}") {
                                    ArrowPreference(
                                        title = "${override.date.format(dateFormatter)} · ${override.name}",
                                        summary = if (override.isOffDay) {
                                            t("法定/校级休假（课程停排）", "Holiday (no classes)")
                                        } else {
                                            t("调休教学日", "Makeup school day")
                                        },
                                        startAction = { PreferenceIcon(AppIcons.DateRange) },
                                        endActions = {
                                            IconButton(onClick = { onRemoveHolidayOverride(override.date) }) {
                                                Icon(
                                                    imageVector = AppIcons.Close,
                                                    contentDescription = t("删除", "Delete"),
                                                    modifier = Modifier.size(18.dp),
                                                )
                                            }
                                        },
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun CustomHolidayDialog(
    date: LocalDate,
    onDismiss: () -> Unit,
    onConfirm: (String, Boolean) -> Unit,
) {
    var name by remember { mutableStateOf("") }
    var isOffDay by remember { mutableStateOf(true) }

    HuiniaoDialog(
        show = true,
        title = t("配置日期：${date.format(dateFormatter)}", "Date: ${date.format(dateFormatter)}"),
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
            TextField(
                value = name,
                onValueChange = { name = it },
                label = t("节假日或调休事由", "Holiday or makeup reason"),
                singleLine = true,
                useLabelAsPlaceholder = false,
                modifier = Modifier.fillMaxWidth(),
            )
            Text(
                text = t("日程属性设定：", "Day type:"),
                style = COUITheme.textStyles.buttonS,
                color = COUITheme.colorScheme.labelSecondary,
            )
            FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                Chip(
                    selected = isOffDay,
                    onClick = { isOffDay = true },
                    label = t("休假 (停排课程)", "Holiday (no classes)"),
                )
                Chip(
                    selected = !isOffDay,
                    onClick = { isOffDay = false },
                    label = t("调休教学日", "Makeup school day"),
                )
            }
        }
        DialogButtonBar(
            negative = DialogButtonBarAction(text = t("取消", "Cancel"), onClick = onDismiss),
            positive = DialogButtonBarAction(
                text = t("保存配置", "Save"),
                recommended = true,
                onClick = { onConfirm(name.ifBlank { t("自定义安排", "Custom day") }, isOffDay) },
            ),
        )
    }
}

@Composable
private fun CustomMirrorDialog(
    initialValue: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    var text by remember {
        mutableStateOf(
            initialValue.ifBlank { "https://ghproxy.net/https://raw.githubusercontent.com/irvingwu0v0/holiday-cn/master" },
        )
    }

    HuiniaoDialog(
        show = true,
        title = t("自定义数据源 / ghproxy", "Custom source / ghproxy"),
        onDismissRequest = onDismiss,
    ) {
        Column(Modifier.padding(horizontal = 24.dp).padding(bottom = 18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
                text = t(
                    "支持输入自建 ghproxy 代理前缀或完整的 holiday-cn 镜像仓库根地址：",
                    "Enter a self-hosted ghproxy prefix or the root URL of a holiday-cn mirror:",
                ),
                style = COUITheme.textStyles.bodyS,
                color = COUITheme.colorScheme.labelSecondary,
            )
            TextField(
                value = text,
                onValueChange = { text = it },
                label = t("镜像地址或代理 URL", "Mirror or proxy URL"),
                singleLine = false,
                useLabelAsPlaceholder = false,
                modifier = Modifier.fillMaxWidth(),
            )
        }
        DialogButtonBar(
            negative = DialogButtonBarAction(text = t("取消", "Cancel"), onClick = onDismiss),
            positive = DialogButtonBarAction(
                text = t("保存并同步", "Save and sync"),
                enabled = text.isNotBlank(),
                recommended = true,
                onClick = { if (text.isNotBlank()) onConfirm(text.trim()) },
            ),
        )
    }
}

private fun formatTime(epochMillis: Long): String {
    if (epochMillis <= 0L) return t("尚未执行同步", "Never synced")
    return Instant.ofEpochMilli(epochMillis)
        .atZone(ZoneId.systemDefault())
        .format(timeFormatter)
}

@Composable
private fun MakeupDayDialog(
    date: LocalDate,
    currentTarget: Int,
    isOverridden: Boolean,
    onSelectWeekday: (Int) -> Unit,
    onRest: () -> Unit,
    onRestore: () -> Unit,
    onDismiss: () -> Unit,
) {
    val weekdays = listOf(
        1 to t("周一", "Mon"), 2 to t("周二", "Tue"), 3 to t("周三", "Wed"), 4 to t("周四", "Thu"),
        5 to t("周五", "Fri"), 6 to t("周六", "Sat"), 7 to t("周日", "Sun"),
    )
    HuiniaoDialog(
        show = true,
        title = t("${date.format(dateFormatter)} 调休安排", "${date.format(dateFormatter)} makeup arrangement"),
        summary = if (isOverridden) t("已手动校准", "Manually adjusted") else null,
        onDismissRequest = onDismiss,
    ) {
        Column(
            modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = t("选择对应补课星期：", "Choose the weekday to follow:"),
                style = COUITheme.textStyles.buttonS,
                color = COUITheme.colorScheme.labelSecondary,
            )
            weekdays.chunked(4).forEach { row ->
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                    row.forEach { (code, name) ->
                        val selected = currentTarget == code
                        Chip(
                            selected = selected,
                            onClick = { onSelectWeekday(code) },
                            label = name,
                            modifier = Modifier.weight(1f),
                            minWidth = 0.dp,
                        )
                    }
                    repeat(4 - row.size) { Spacer(Modifier.weight(1f)) }
                }
            }
            Card(Modifier.fillMaxWidth()) {
                CardListGroup {
                    item(key = "rest") {
                        ArrowPreference(
                            title = t("按休息日处理", "Treat as a day off"),
                            summary = if (currentTarget == 0) t("当前已是休息日", "Currently a day off") else null,
                            selected = currentTarget == 0,
                            startAction = { PreferenceIcon(AppIcons.Close) },
                            onClick = onRest,
                        )
                    }
                    item(key = "restore") {
                        ArrowPreference(
                            title = t("恢复系统推算", "Restore automatic"),
                            summary = t("按节假日数据自动判断补课安排", "Use the holiday data to detect makeup classes"),
                            startAction = { PreferenceIcon(AppIcons.Restore) },
                            onClick = onRestore,
                        )
                    }
                }
            }
        }
        DialogButtonBar(
            negative = DialogButtonBarAction(text = t("关闭", "Close"), onClick = onDismiss),
            positive = null,
        )
    }
}
