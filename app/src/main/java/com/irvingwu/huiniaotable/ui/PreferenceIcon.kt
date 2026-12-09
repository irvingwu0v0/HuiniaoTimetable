package com.irvingwu.huiniaotable.ui

import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.theme.COUITheme

@Composable
internal fun PreferenceIcon(vector: ImageVector) {
    Icon(
        imageVector = vector,
        contentDescription = null,
        modifier = Modifier.size(24.dp),
        tint = COUITheme.colorScheme.labelPrimary,
    )
}
