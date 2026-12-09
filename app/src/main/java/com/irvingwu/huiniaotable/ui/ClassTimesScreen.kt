package com.irvingwu.huiniaotable.ui

import com.irvingwu.huiniaotable.ui.components.HuiniaoPageList
import com.irvingwu.huiniaotable.ui.components.HuiniaoPageScaffold
import com.irvingwu.huiniaotable.ui.components.HuiniaoTopBarStyle
import com.irvingwu.huiniaotable.ui.icons.AppIcons
import io.github.suqi8.coui.kmp.basic.*
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.PreferenceCategory

import android.widget.Toast
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.ClipEntry
import androidx.compose.ui.platform.LocalClipboard
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.irvingwu.huiniaotable.data.AppState
import com.irvingwu.huiniaotable.data.Campus
import com.irvingwu.huiniaotable.data.CampusBuilding
import com.irvingwu.huiniaotable.data.ClassTimes
import com.irvingwu.huiniaotable.data.ClockTime
import com.irvingwu.huiniaotable.t
import com.irvingwu.huiniaotable.ui.components.HuiniaoDialog
import com.irvingwu.huiniaotable.ui.components.HuiniaoBottomSheet
import kotlinx.coroutines.launch

/**
 * 作息时间与校区楼宇独立配置页面。
 */
@Composable
fun ClassTimesScreen(
    state: AppState,
    onBack: () -> Unit,
    onSelectCampus: (Campus) -> Unit,
    onSelectBuilding: (CampusBuilding) -> Unit,
    onSelectBuildingScheme: (String, CampusBuilding) -> Unit,
    onImportConfig: (String) -> Boolean,
    onResetConfig: () -> Unit,
    onUpdatePeriodTime: (schemeId: String, slotIndex: Int, start: String, end: String) -> Unit,
    onSelectLunchBreakSlot: (Int) -> Unit = {},
    onSaveScheme: (schemeId: String, label: String, campus: String, periods: List<ClockTime>, isDefault: Boolean) -> Unit = { _, _, _, _, _ -> },
    onDeleteScheme: (schemeId: String) -> Unit = {},
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()

    val schemes = ClassTimes.allBuildings
    var selectedSchemeId by remember(schemes) {
        mutableStateOf(schemes.firstOrNull()?.id ?: ClassTimes.defaultBuilding.id)
    }
    val activeScheme = schemes.firstOrNull { it.id == selectedSchemeId } ?: ClassTimes.defaultBuilding

    // 专属方案编辑页面状态（null 表示在主配置页，CampusBuilding 表示编辑现有方案，empty 表示新建方案）
    var editingScheme by remember { mutableStateOf<CampusBuilding?>(null) }
    var isCreatingScheme by remember { mutableStateOf(false) }

    if (isCreatingScheme) {
        SchemeEditScreen(
            initialScheme = null,
            allCampuses = ClassTimes.campuses,
            onBack = { isCreatingScheme = false },
            onSave = { id, label, campus, periods, isDefault ->
                onSaveScheme(id, label, campus, periods, isDefault)
                selectedSchemeId = id
                isCreatingScheme = false
            },
        )
        return
    }

    if (editingScheme != null) {
        SchemeEditScreen(
            initialScheme = editingScheme,
            allCampuses = ClassTimes.campuses,
            onBack = { editingScheme = null },
            onSave = { id, label, campus, periods, isDefault ->
                onSaveScheme(id, label, campus, periods, isDefault)
                selectedSchemeId = id
                editingScheme = null
            },
            onDelete = { id ->
                onDeleteScheme(id)
                selectedSchemeId = ClassTimes.defaultBuilding.id
                editingScheme = null
            },
        )
        return
    }

    BackHandler(onBack = onBack)

    var showImportDialog by remember { mutableStateOf(false) }
    var showExportDialog by remember { mutableStateOf(false) }
    var showDefaultSchemeDialog by remember { mutableStateOf(false) }
    var showLunchBreakDialog by remember { mutableStateOf(false) }
    var activeBuildingKey by remember { mutableStateOf<String?>(null) }

    val groupedSchemes = remember(schemes) {
        schemes.groupBy { it.campus.ifBlank { t("主校区", "Main Campus") } }
    }

    val activeSchemePeriods = ClassTimes.periods(activeScheme)
    val defaultGapSlot = remember(activeSchemePeriods) { ClassTimes.findLargestGapSlot(activeSchemePeriods) }
    val defaultP1 = activeSchemePeriods.getOrNull(defaultGapSlot - 1)
    val defaultP2 = activeSchemePeriods.getOrNull(defaultGapSlot)
    val defaultGapMinutes = if (defaultP1 != null && defaultP2 != null) ClassTimes.gapMinutesBetween(defaultP1, defaultP2) else 0

    HuiniaoPageScaffold(
        title = t("作息时间", "Period times"),
        onBack = onBack,
        topBarStyle = HuiniaoTopBarStyle.Large,
        overlayContent = {
            if (showDefaultSchemeDialog) {
                GroupedSingleChoiceDialog(
                    icon = AppIcons.Schedule,
                    title = t("未指定楼宇默认作息方案", "Default schedule for unmatched buildings"),
                    groupedItems = groupedSchemes,
                    selectedItem = state.timeTable,
                    itemTitle = { it.label },
                    onItemSelected = { onSelectBuilding(it) },
                    onDismissRequest = { showDefaultSchemeDialog = false },
                )
            }

            if (showLunchBreakDialog) {
                data class LunchChoice(val slot: Int, val title: String, val subtitle: String)
                val lunchChoices = buildList {
                    add(
                        LunchChoice(
                            slot = 0,
                            title = t("默认", "Default"),
                            subtitle = t(
                                "第 $defaultGapSlot 节课后 相差 $defaultGapMinutes 分钟",
                                "$defaultGapMinutes min after period $defaultGapSlot",
                            ),
                        ),
                    )
                    for (s in 1 until activeSchemePeriods.size) {
                        val p1 = activeSchemePeriods[s - 1]
                        val p2 = activeSchemePeriods[s]
                        val gap = ClassTimes.gapMinutesBetween(p1, p2)
                        add(
                            LunchChoice(
                                slot = s,
                                title = t("第 $s 节后", "After period $s"),
                                subtitle = t("与下一节相差 $gap 分钟", "$gap min until the next period"),
                            ),
                        )
                    }
                }
                val currentChoice = lunchChoices.firstOrNull { it.slot == state.lunchBreakSlotOverride } ?: lunchChoices.first()

                SingleChoiceDialog(
                    icon = AppIcons.WbSunny,
                    title = t("选择中午午休时段", "Select lunch break"),
                    items = lunchChoices,
                    selectedItem = currentChoice,
                    itemTitle = { it.title },
                    itemSubtitle = { it.subtitle },
                    onItemSelected = { choice ->
                        onSelectLunchBreakSlot(choice.slot)
                        if (choice.slot == 0) {
                            Toast.makeText(
                                context,
                                t(
                                    "已恢复为默认午休时段（第 $defaultGapSlot 节后）",
                                    "Default lunch break restored (after period $defaultGapSlot)",
                                ),
                                Toast.LENGTH_SHORT,
                            ).show()
                        } else {
                            Toast.makeText(
                                context,
                                t(
                                    "午休时段已设为第 ${choice.slot} 节课后",
                                    "Lunch break set after period ${choice.slot}",
                                ),
                                Toast.LENGTH_SHORT,
                            ).show()
                        }
                    },
                    onDismissRequest = { showLunchBreakDialog = false },
                )
            }

            activeBuildingKey?.let { buildingKey ->
                GroupedSingleChoiceDialog(
                    icon = AppIcons.Domain,
                    title = t("配置「$buildingKey」作息方案", "Schedule for $buildingKey"),
                    groupedItems = groupedSchemes,
                    selectedItem = state.schemeForKey(buildingKey),
                    itemTitle = { it.label },
                    onItemSelected = { onSelectBuildingScheme(buildingKey, it) },
                    onDismissRequest = { activeBuildingKey = null },
                )
            }

            if (showImportDialog) {
                ImportJsonDialog(
                    onDismiss = { showImportDialog = false },
                    onConfirm = { json ->
                        val success = onImportConfig(json)
                        if (success) {
                            Toast.makeText(context, t("作息配置已成功导入", "Schedule imported"), Toast.LENGTH_SHORT).show()
                            showImportDialog = false
                        } else {
                            Toast.makeText(context, t("导入失败：JSON 格式不正确", "Import failed: invalid JSON"), Toast.LENGTH_LONG).show()
                        }
                    },
                )
            }

            if (showExportDialog) {
                val exportedJson = remember { ClassTimes.exportJson() }
                HuiniaoDialog(
                    show = true,
                    title = t("导出作息配置 JSON", "Export schedule JSON"),
                    summary = t("以下为当前生效作息规范的完整结构化定义：", "The complete active schedule definition:"),
                    onDismissRequest = { showExportDialog = false },
                ) {
                    TextField(
                        value = exportedJson,
                        onValueChange = {},
                        readOnly = true,
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 24.dp).height(240.dp),
                        textStyle = COUITheme.textStyles.bodyS,
                    )
                    DialogButtonBar(
                        negative = DialogButtonBarAction(text = t("关闭", "Close"), onClick = { showExportDialog = false }),
                        positive = DialogButtonBarAction(
                            text = t("复制到剪贴板", "Copy to clipboard"),
                            recommended = true,
                            onClick = {
                                clipboardScope.launch {
                                    clipboard.setClipEntry(
                                        ClipEntry(android.content.ClipData.newPlainText("huiniao-schedule", exportedJson)),
                                    )
                                }
                                Toast.makeText(context, t("已将配置复制到剪贴板", "Configuration copied"), Toast.LENGTH_SHORT).show()
                                showExportDialog = false
                            },
                        ),
                    )
                }
            }
        },
        actions = {
            IconButton(onClick = { isCreatingScheme = true }) {
                Icon(imageVector = AppIcons.Add, contentDescription = t("新建方案", "New schedule"))
            }
        },
    ) { scope ->
        HuiniaoPageList(scope = scope) {
            // ---- 图形化节次起止时间与编辑入口 ----
            item(key = "overview") {
                PreferenceCategory(
                    title = t("节次时间", "Periods"),
                    endWidget = {
                        TextButton(
                            text = t("编辑此方案", "Edit schedule"),
                            onClick = { editingScheme = activeScheme },
                        )
                    },
                )
                Card(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                    if (schemes.size > 1) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                        ) {
                            schemes.forEach { scheme ->
                                Chip(
                                    selected = scheme.id == selectedSchemeId,
                                    onClick = { selectedSchemeId = scheme.id },
                                    label = scheme.fullLabel,
                                )
                            }
                        }
                        HorizontalDivider(modifier = Modifier.padding(horizontal = 16.dp), color = COUITheme.colorScheme.divider)
                    }

                    val periods = ClassTimes.periods(activeScheme)
                    periods.forEachIndexed { idx, clockTime ->
                        val slot = idx + 1
                        Row(
                            modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp, vertical = 8.dp),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween,
                        ) {
                            Text(t("第 $slot 节", "Period $slot"), style = COUITheme.textStyles.bodyXL)
                            Text("${clockTime.start} – ${clockTime.end}", style = COUITheme.textStyles.bodyM,
                                color = COUITheme.colorScheme.labelSecondary)
                        }

                        if (slot == state.effectiveLunchBreakSlot && idx < periods.size - 1) {
                            Box(Modifier.padding(horizontal = 16.dp, vertical = 4.dp)) {
                                TopTips(
                                    text = t("中午午休时段（第 $slot 节后开始）", "Lunch break (after period $slot)"),
                                    visible = true,
                                    modifier = Modifier.fillMaxWidth(),
                                    startIcon = {
                                        Icon(
                                            imageVector = AppIcons.WbSunny,
                                            contentDescription = null,
                                            tint = COUITheme.colorScheme.primary,
                                            modifier = Modifier.size(TopTipsDefaults.IconSize),
                                        )
                                    },
                                    cornerRadius = 16.dp,
                                )
                            }
                        }

                        if (idx < periods.size - 1) {
                            HorizontalDivider(
                                modifier = Modifier.padding(horizontal = 16.dp),
                                color = COUITheme.colorScheme.divider.copy(alpha = 0.5f),
                            )
                        }
                    }
                }
            }

            // ---- 基准校区与默认作息方案 ----
            item(key = "campus_defaults") {
                PreferenceCategory(title = t("基准校区与默认作息", "Campus & default schedule"))
                Card(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                    CardListGroup {
                        item(key = "campus") {
                            BasicComponent(
                                title = t("默认基准校区", "Default campus"),
                                summary = t(
                                    "未匹配到特定教学楼时，按该校区默认时段核算",
                                    "Classes in unmatched buildings use this campus's schedule",
                                ),
                                startAction = { PreferenceIcon(AppIcons.Apartment) },
                                bottomAction = {
                                    SegmentButton(
                                        items = Campus.entries.map { it.label },
                                        selectedIndex = Campus.entries.indexOf(state.campus).coerceAtLeast(0),
                                        onSelectedIndexChange = { onSelectCampus(Campus.entries[it]) },
                                        modifier = Modifier.fillMaxWidth().padding(top = 4.dp),
                                    )
                                },
                            )
                        }
                        item(key = "default_scheme") {
                            ArrowPreference(
                                title = t("未指定楼宇默认作息", "Default schedule for unmatched buildings"),
                                summary = "${state.timeTable.label} (${state.timeTable.campus})",
                                startAction = { PreferenceIcon(AppIcons.Schedule) },
                                onClick = { showDefaultSchemeDialog = true },
                            )
                        }
                        item(key = "lunch") {
                            ArrowPreference(
                                title = t("中午午休开始时段", "Lunch break start"),
                                summary = t("第 ${state.effectiveLunchBreakSlot} 节后", "After period ${state.effectiveLunchBreakSlot}"),
                                startAction = { PreferenceIcon(AppIcons.WbSunny) },
                                onClick = { showLunchBreakDialog = true },
                            )
                        }
                    }
                }
            }

            // ---- 课表教学楼方案映射（不分校区显示所有楼宇） ----
            if (state.buildingKeys.isNotEmpty()) {
                item(key = "building_mapping") {
                    PreferenceCategory(title = t("楼宇作息映射", "Building schedule mapping"))
                    Card(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                        CardListGroup {
                            state.buildingKeys.forEach { key ->
                                val scheme = state.schemeForKey(key)
                                item(key = key) {
                                    ArrowPreference(
                                        title = key,
                                        summary = scheme.label,
                                        startAction = { PreferenceIcon(AppIcons.Domain) },
                                        onClick = { activeBuildingKey = key },
                                    )
                                }
                            }
                        }
                    }
                }
            }
            item(key = "scheme_management") {
                PreferenceCategory(title = t("方案管理", "Manage schedules"))
                Card(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                    CardListGroup {
                        item(key = "import_json") {
                            ArrowPreference(
                                title = t("导入 JSON", "Import JSON"),
                                startAction = { PreferenceIcon(AppIcons.FileUpload) },
                                onClick = { showImportDialog = true },
                            )
                        }
                        item(key = "export_json") {
                            ArrowPreference(
                                title = t("导出 JSON", "Export JSON"),
                                startAction = { PreferenceIcon(AppIcons.FileDownload) },
                                onClick = { showExportDialog = true },
                            )
                        }
                        item(key = "reset_schedule") {
                            ArrowPreference(
                                title = t("恢复标准作息", "Restore standard schedule"),
                                startAction = { PreferenceIcon(AppIcons.RestartAlt) },
                                onClick = {
                                    onResetConfig()
                                    Toast.makeText(context, t("已恢复标准作息", "Standard schedule restored"), Toast.LENGTH_SHORT).show()
                                },
                            )
                        }
                    }
                }
            }
        }
    }
}

/**
 * 专门的作息方案编辑页面：配置校区、方案名称，并在起止时间输入框旁提供可视化时间选择器。
 */
@Composable
fun SchemeEditScreen(
    initialScheme: CampusBuilding?,
    allCampuses: List<String>,
    onBack: () -> Unit,
    onSave: (id: String, label: String, campus: String, periods: List<ClockTime>, isDefault: Boolean) -> Unit,
    onDelete: ((String) -> Unit)? = null,
) {
    val context = LocalContext.current
    val isNew = (initialScheme == null)
    val schemeId = remember { initialScheme?.id ?: ClassTimes.generateNewSchemeId() }

    var label by remember { mutableStateOf(initialScheme?.label ?: "") }
    var campus by remember {
        mutableStateOf(initialScheme?.campus ?: (allCampuses.firstOrNull() ?: t("主校区", "Main Campus")))
    }

    val initialPeriods = remember(initialScheme) {
        val list = if (initialScheme != null) {
            ClassTimes.periods(initialScheme)
        } else {
            ClassTimes.DEFAULT_MAINLAND_PERIODS
        }
        list.map { it.start to it.end }
    }

    var periodTimes by remember {
        mutableStateOf(initialPeriods)
    }

    BackHandler(onBack = onBack)

    val timeRegex = Regex("^([01]?\\d|2[0-3]):[0-5]\\d$")

    var timePickerVisible by remember { mutableStateOf(false) }
    var pickSlot by remember { mutableStateOf(0) }
    var pickIsStart by remember { mutableStateOf(true) }
    var pickDraft by remember { mutableStateOf(TimeValue(8, 0)) }

    val onPickTime: (slotIndex: Int, isStart: Boolean) -> Unit = { slotIndex, isStart ->
        val currentStr = if (isStart) periodTimes[slotIndex].first else periodTimes[slotIndex].second
        val parts = currentStr.split(":")
        pickDraft = TimeValue(
            hour = (parts.getOrNull(0)?.toIntOrNull() ?: 8).coerceIn(0, 23),
            minute = (parts.getOrNull(1)?.toIntOrNull() ?: 0).coerceIn(0, 59),
        )
        pickIsStart = isStart
        pickSlot = slotIndex
        timePickerVisible = true
    }

    val applyPickedTime = {
        val formatted = String.format("%02d:%02d", pickDraft.hour, pickDraft.minute)
        val updated = periodTimes.toMutableList()
        val (s, e) = updated[pickSlot]
        updated[pickSlot] = if (pickIsStart) formatted to e else s to formatted
        periodTimes = updated
        timePickerVisible = false
    }

    val saveAction = {
        val trimmedLabel = label.trim().ifBlank {
            if (isNew) t("新方案", "New schedule") else t("默认作息", "Default schedule")
        }
        val trimmedCampus = campus.trim().ifBlank { t("主校区", "Main Campus") }
        val anyInvalid = periodTimes.any { (s, e) -> !timeRegex.matches(s.trim()) || !timeRegex.matches(e.trim()) }
        if (anyInvalid) {
            Toast.makeText(
                context,
                t("请确保所有节次时间格式为 HH:mm（如 08:00）", "Use HH:mm for every period time (for example 08:00)"),
                Toast.LENGTH_SHORT,
            ).show()
        } else {
            val clockTimes = periodTimes.map { (s, e) -> ClockTime(s.trim(), e.trim()) }
            onSave(schemeId, trimmedLabel, trimmedCampus, clockTimes, isNew && ClassTimes.allBuildings.isEmpty())
            Toast.makeText(context, t("作息方案已保存", "Schedule saved"), Toast.LENGTH_SHORT).show()
            onBack()
        }
    }

    HuiniaoPageScaffold(
        title = if (isNew) t("新建作息方案", "New schedule") else t("编辑作息方案", "Edit schedule"),
        onBack = onBack,
        topBarStyle = HuiniaoTopBarStyle.Large,
        overlayContent = {
            HuiniaoBottomSheet(
                show = timePickerVisible,
                title = t(
                    "第 ${pickSlot + 1} 节 · ${if (pickIsStart) "开始" else "结束"}时间",
                    "Period ${pickSlot + 1} · ${if (pickIsStart) "start" else "end"} time",
                ),
                startAction = {
                    IconButton(onClick = { timePickerVisible = false }) {
                        Icon(AppIcons.Close, t("关闭", "Close"))
                    }
                },
                endAction = {
                    IconButton(onClick = applyPickedTime) {
                        Icon(AppIcons.Check, t("确定", "Confirm"))
                    }
                },
                onDismissRequest = { timePickerVisible = false },
            ) {
                Column(
                    Modifier.fillMaxWidth().padding(horizontal = 16.dp).padding(bottom = 16.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp),
                ) {
                    TimePicker(
                        value = pickDraft,
                        onValueChange = { pickDraft = it },
                        is24Hour = true,
                        modifier = Modifier.fillMaxWidth(),
                    )
                    DialogButtonBar(
                        negative = DialogButtonBarAction(text = t("取消", "Cancel"), onClick = { timePickerVisible = false }),
                        positive = DialogButtonBarAction(
                            text = t("确定", "Confirm"),
                            recommended = true,
                            onClick = applyPickedTime,
                        ),
                    )
                }
            }
        },
        actions = {
            TextButton(
                text = t("保存", "Save"),
                onClick = saveAction,
            )
        },
    ) { scope ->
        HuiniaoPageList(scope = scope) {
            // 方案与校区卡片
            item(key = "scheme_info") {
                PreferenceCategory(title = t("方案与校区基础设置", "Schedule and campus"))
                Card(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextField(
                            value = label,
                            onValueChange = { label = it },
                            label = t("方案 / 楼宇名称", "Schedule / building name"),
                            singleLine = true,
                            useLabelAsPlaceholder = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        TextField(
                            value = campus,
                            onValueChange = { campus = it },
                            label = t("所属校区", "Campus"),
                            singleLine = true,
                            useLabelAsPlaceholder = false,
                            modifier = Modifier.fillMaxWidth(),
                        )
                        if (allCampuses.isNotEmpty()) {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                allCampuses.forEach { cName ->
                                    Chip(
                                        selected = (campus == cName),
                                        onClick = { campus = cName },
                                        label = cName,
                                    )
                                }
                            }
                        }
                    }
                }
            }

            // 节次起止时间
            item(key = "period_times") {
                PreferenceCategory(title = t("各节次起止时间", "Period start and end times"))
                Card(Modifier.padding(horizontal = 16.dp).padding(bottom = 16.dp)) {
                    Column(Modifier.padding(horizontal = 16.dp, vertical = 8.dp)) {
                    periodTimes.forEachIndexed { idx, (start, end) ->
                        val slot = idx + 1
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(vertical = 4.dp),
                            verticalArrangement = Arrangement.spacedBy(6.dp),
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                            ) {
                                Surface(
                                    shape = RoundedCornerShape(6.dp),
                                    color = COUITheme.colorScheme.secondaryContainer,
                                    modifier = Modifier.size(28.dp),
                                ) {
                                    Box(contentAlignment = Alignment.Center) {
                                        Text(
                                            text = "$slot",
                                            style = COUITheme.textStyles.buttonS,
                                            fontWeight = FontWeight.Bold,
                                            color = COUITheme.colorScheme.labelOnColor,
                                        )
                                    }
                                }
                                Text(
                                    text = t("第 $slot 节", "Period $slot"),
                                    style = COUITheme.textStyles.bodyM,
                                    fontWeight = FontWeight.Medium,
                                )
                            }

                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp),
                                verticalAlignment = Alignment.CenterVertically,
                            ) {
                                TextField(
                                    value = start,
                                    onValueChange = { newS ->
                                        val updated = periodTimes.toMutableList()
                                        updated[idx] = newS to updated[idx].second
                                        periodTimes = updated
                                    },
                                    label = t("开始", "Start"),
                                    singleLine = true,
                                    useLabelAsPlaceholder = false,
                                    modifier = Modifier.weight(1f),
                                    trailingIcon = {
                                        IconButton(onClick = { onPickTime(idx, true) }) {
                                            Icon(
                                                imageVector = AppIcons.Schedule,
                                                contentDescription = t("选择第 $slot 节开始时间", "Select start time for period $slot"),
                                                tint = COUITheme.colorScheme.primary,
                                            )
                                        }
                                    },
                                )

                                TextField(
                                    value = end,
                                    onValueChange = { newE ->
                                        val updated = periodTimes.toMutableList()
                                        updated[idx] = updated[idx].first to newE
                                        periodTimes = updated
                                    },
                                    label = t("结束", "End"),
                                    singleLine = true,
                                    useLabelAsPlaceholder = false,
                                    modifier = Modifier.weight(1f),
                                    trailingIcon = {
                                        IconButton(onClick = { onPickTime(idx, false) }) {
                                            Icon(
                                                imageVector = AppIcons.Schedule,
                                                contentDescription = t("选择第 $slot 节结束时间", "Select end time for period $slot"),
                                                tint = COUITheme.colorScheme.primary,
                                            )
                                        }
                                    },
                                )
                            }
                        }
                        if (idx < periodTimes.size - 1) {
                            HorizontalDivider(
                                modifier = Modifier.padding(vertical = 4.dp),
                                color = COUITheme.colorScheme.divider.copy(alpha = 0.5f),
                            )
                        }
                    }
                    }
                }
            }

            if (!isNew && onDelete != null && ClassTimes.allBuildings.size > 1) {
                item {
                    TextButton(
                        text = t("删除此作息方案", "Delete this schedule"),
                        onClick = {
                            onDelete(schemeId)
                            Toast.makeText(context, t("已删除作息方案", "Schedule deleted"), Toast.LENGTH_SHORT).show()
                            onBack()
                        },
                        modifier = Modifier.fillMaxWidth().padding(horizontal = 16.dp),
                        colors = ButtonDefaults.textButtonColors(textColor = COUITheme.colorScheme.error),
                    )
                }
            }
        }
    }
}

@Composable
private fun ImportJsonDialog(
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit,
) {
    val context = LocalContext.current
    val clipboard = LocalClipboard.current
    val clipboardScope = rememberCoroutineScope()
    var text by remember { mutableStateOf("") }

    HuiniaoDialog(
        show = true,
        title = t("导入作息配置 JSON", "Import schedule JSON"),
        onDismissRequest = onDismiss,
    ) {
        Column(
            Modifier.padding(horizontal = 24.dp).padding(bottom = 18.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
            Text(
                text = t(
                    "粘贴包含 schemes 及 periods 的作息规范 JSON，系统将动态更新各校区时段与楼栋匹配规则：",
                    "Paste schedule JSON containing schemes and periods to update campus times and building matching:",
                ),
                style = COUITheme.textStyles.bodyS,
                color = COUITheme.colorScheme.labelSecondary,
            )
            Button(
                onClick = {
                    clipboardScope.launch {
                        clipboard.getClipEntry()?.clipData?.let { data ->
                            data.getItemAt(0)?.coerceToText(context)?.toString()?.let { text = it }
                        }
                    }
                },
                modifier = Modifier.fillMaxWidth(),
            ) {
                Icon(imageVector = AppIcons.ContentPaste, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(Modifier.width(6.dp))
                Text(t("从剪贴板粘贴", "Paste from clipboard"))
            }

            TextField(
                value = text,
                onValueChange = { text = it },
                label = t("JSON 内容", "JSON"),
                useLabelAsPlaceholder = false,
                modifier = Modifier.fillMaxWidth().height(200.dp),
                textStyle = COUITheme.textStyles.bodyS,
            )
        }
        DialogButtonBar(
            negative = DialogButtonBarAction(text = t("取消", "Cancel"), onClick = onDismiss),
            positive = DialogButtonBarAction(
                text = t("解析并应用", "Parse and apply"),
                enabled = text.isNotBlank(),
                recommended = true,
                onClick = { onConfirm(text.trim()) },
            ),
        )
    }
}
