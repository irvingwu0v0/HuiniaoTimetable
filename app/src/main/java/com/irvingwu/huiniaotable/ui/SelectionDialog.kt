package com.irvingwu.huiniaotable.ui

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.irvingwu.huiniaotable.t
import com.irvingwu.huiniaotable.ui.components.HuiniaoDialog
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.preference.RadioButtonPreference
import io.github.suqi8.coui.kmp.theme.COUITheme

/**
 * 单选确认对话框（COUI 17 OverlayDialog + 模糊材质）。
 */
@Composable
fun <T> SingleChoiceDialog(
    icon: ImageVector? = null,
    title: String,
    items: List<T>,
    selectedItem: T?,
    itemTitle: (T) -> String,
    itemSubtitle: ((T) -> String?)? = null,
    onItemSelected: (T) -> Unit,
    onDismissRequest: () -> Unit,
    dismissButtonText: String = t("取消", "Cancel"),
) {
    ChoiceDialogShell(title = title, icon = icon, dismissButtonText = dismissButtonText, onDismissRequest = onDismissRequest) {
        items.forEach { item ->
            ChoiceRow(
                selected = item == selectedItem,
                title = itemTitle(item),
                subtitle = itemSubtitle?.invoke(item),
                onClick = {
                    onItemSelected(item)
                    onDismissRequest()
                },
            )
        }
    }
}

/**
 * 按分类（如校区）展示小标题的分组单选确认对话框。
 */
@Composable
fun <T> GroupedSingleChoiceDialog(
    icon: ImageVector? = null,
    title: String,
    groupedItems: Map<String, List<T>>,
    selectedItem: T?,
    itemTitle: (T) -> String,
    onItemSelected: (T) -> Unit,
    onDismissRequest: () -> Unit,
    dismissButtonText: String = t("取消", "Cancel"),
) {
    ChoiceDialogShell(title = title, icon = icon, dismissButtonText = dismissButtonText, onDismissRequest = onDismissRequest) {
        groupedItems.forEach { (groupTitle, items) ->
            if (groupTitle.isNotBlank()) {
                Text(
                    text = groupTitle,
                    style = COUITheme.textStyles.buttonM,
                    fontWeight = FontWeight.SemiBold,
                    color = COUITheme.colorScheme.primary,
                    modifier = Modifier.padding(start = 16.dp, top = 10.dp, bottom = 4.dp),
                )
            }
            items.forEach { item ->
                ChoiceRow(
                    selected = item == selectedItem,
                    title = itemTitle(item),
                    onClick = {
                        onItemSelected(item)
                        onDismissRequest()
                    },
                )
            }
        }
    }
}

@Composable
private fun ChoiceDialogShell(
    title: String,
    icon: ImageVector?,
    dismissButtonText: String,
    onDismissRequest: () -> Unit,
    content: @Composable ColumnScope.() -> Unit,
) {
    HuiniaoDialog(
        show = true,
        title = title,
        onDismissRequest = onDismissRequest,
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 8.dp)
                .heightIn(max = 420.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(2.dp),
            content = content,
        )
        DialogButtonBar(
            negative = DialogButtonBarAction(text = dismissButtonText, onClick = onDismissRequest),
            positive = null,
        )
    }
}

@Composable
private fun ChoiceRow(
    selected: Boolean,
    title: String,
    subtitle: String? = null,
    onClick: () -> Unit,
) {
    RadioButtonPreference(
        title = title,
        summary = subtitle,
        selected = selected,
        onClick = onClick,
    )
}
