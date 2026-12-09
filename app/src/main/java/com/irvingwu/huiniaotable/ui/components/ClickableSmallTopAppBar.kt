package com.irvingwu.huiniaotable.ui.components

import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.systemBars
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalWindowInfo
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.irvingwu.huiniaotable.t
import com.irvingwu.huiniaotable.ui.icons.AppIcons
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.Surface
import io.github.suqi8.coui.kmp.basic.Text
import io.github.suqi8.coui.kmp.basic.TopAppBarDefaults
import io.github.suqi8.coui.kmp.theme.COUITheme

/**
 * COUI 小顶栏的可点击标题变体：标题 + 下箭头，用于点击「第 N 周」直接切换周次。
 * 尺寸、字号与 [io.github.suqi8.coui.kmp.basic.SmallTopAppBar] 保持一致。
 */
@Composable
internal fun ClickableSmallTopAppBar(
    title: String,
    subtitle: String,
    color: Color,
    titleColor: Color,
    glow: (@Composable BoxScope.() -> Unit)?,
    navigationIcon: @Composable () -> Unit,
    actions: @Composable RowScope.() -> Unit,
    onTitleClick: () -> Unit,
) {
    val colors = COUITheme.colorScheme
    val density = LocalDensity.current
    val windowHeight = with(density) { LocalWindowInfo.current.containerSize.height.toDp() }
    val titleSize = with(density) { TopAppBarDefaults.SmallTitleTextSize.toSp() }
    Surface(color = color) {
        Box(
            Modifier.fillMaxWidth()
                .background(color)
                .windowInsetsPadding(WindowInsets.systemBars.only(WindowInsetsSides.Top)),
        ) {
            glow?.invoke(this)
            BoxWithConstraints(Modifier.fillMaxWidth()) {
                val horizontal = TopAppBarDefaults.horizontalPadding(maxWidth, windowHeight)
                Row(
                    Modifier.fillMaxWidth().height(TopAppBarDefaults.CollapsedHeight).padding(horizontal = horizontal),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    navigationIcon()
                    Column(Modifier.weight(1f)) {
                        Row(
                            Modifier
                                .clip(RoundedCornerShape(8.dp))
                                .clickable(role = Role.Button, onClick = onTitleClick)
                                .padding(vertical = 2.dp),
                            verticalAlignment = Alignment.CenterVertically,
                        ) {
                            Text(
                                text = title,
                                color = titleColor,
                                fontSize = titleSize,
                                fontWeight = FontWeight.Medium,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                            )
                            Spacer(Modifier.width(2.dp))
                            Icon(
                                imageVector = AppIcons.ArrowDropDown,
                                contentDescription = t("切换周次", "Change week"),
                                modifier = Modifier.size(20.dp),
                                tint = titleColor,
                            )
                        }
                        if (subtitle.isNotEmpty()) {
                            Text(
                                text = subtitle,
                                color = colors.labelSecondaryVariant,
                                style = COUITheme.textStyles.bodyM,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                softWrap = false,
                                modifier = Modifier.padding(top = 3.5.dp),
                            )
                        }
                    }
                    Row(
                        horizontalArrangement = Arrangement.spacedBy(4.dp, Alignment.End),
                        verticalAlignment = Alignment.CenterVertically,
                        content = actions,
                    )
                }
            }
        }
    }
}
