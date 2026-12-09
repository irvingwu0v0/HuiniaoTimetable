@file:OptIn(ExperimentalScrollBarApi::class)

package com.irvingwu.huiniaotable.ui.components

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.asPaddingValues
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListScope
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.max
import com.irvingwu.huiniaotable.t
import com.irvingwu.huiniaotable.ui.icons.AppIcons
import com.irvingwu.huiniaotable.ui.theme.LocalUiPrefs
import io.github.suqi8.coui.kmp.basic.COUIScrollBehavior
import io.github.suqi8.coui.kmp.basic.Icon
import io.github.suqi8.coui.kmp.basic.IconButton
import io.github.suqi8.coui.kmp.basic.Scaffold
import io.github.suqi8.coui.kmp.basic.ScrollBehavior
import io.github.suqi8.coui.kmp.basic.SmallTopAppBar
import io.github.suqi8.coui.kmp.basic.SnackbarHost
import io.github.suqi8.coui.kmp.basic.SnackbarHostState
import io.github.suqi8.coui.kmp.basic.TopAppBar
import io.github.suqi8.coui.kmp.basic.TopAppBarDefaults
import io.github.suqi8.coui.kmp.basic.TopAppBarSearchState
import io.github.suqi8.coui.kmp.basic.VerticalScrollBar
import io.github.suqi8.coui.kmp.basic.glowScrollOffsetPx
import io.github.suqi8.coui.kmp.basic.rememberScrollBarAdapter
import io.github.suqi8.coui.kmp.blur.LayerBackdrop
import io.github.suqi8.coui.kmp.blur.MaterialBlendMode
import io.github.suqi8.coui.kmp.blur.MaterialBlurDefaults
import io.github.suqi8.coui.kmp.blur.MaterialBlurStyle
import io.github.suqi8.coui.kmp.blur.TopAppBarGlow
import io.github.suqi8.coui.kmp.blur.ViewBlurStyle
import io.github.suqi8.coui.kmp.blur.couiMaterialBlur
import io.github.suqi8.coui.kmp.blur.couiViewBlur
import io.github.suqi8.coui.kmp.blur.isRuntimeShaderSupported
import io.github.suqi8.coui.kmp.blur.layerBackdrop
import io.github.suqi8.coui.kmp.blur.rememberLayerBackdrop
import io.github.suqi8.coui.kmp.effect.LocalMaterialBackdrop
import io.github.suqi8.coui.kmp.effect.LocalPopupMaterialBlur
import io.github.suqi8.coui.kmp.effect.MaterialBackdropProvider
import io.github.suqi8.coui.kmp.effect.MaterialBackdropSpec
import io.github.suqi8.coui.kmp.effect.MaterialBlurBlendMode
import io.github.suqi8.coui.kmp.effect.MaterialBlurProvider
import io.github.suqi8.coui.kmp.effect.MaterialBlurSpec
import io.github.suqi8.coui.kmp.interfaces.ExperimentalScrollBarApi
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.utils.overScrollVertical
import io.github.suqi8.coui.kmp.utils.rememberCOUIFlingBehavior
import io.github.suqi8.coui.kmp.utils.scrollEndHaptic
import io.github.suqi8.coui.kmp.utils.COUIPopupUtils.Companion.COUIPopupHost

/** 底部浮动导航栏占用的高度，页面列表据此预留尾部空间。 */
val LocalPageBottomPadding = staticCompositionLocalOf { 0.dp }

/** 当前页面记录的可模糊背景；弹窗与面板据此绘制 COUI 17 材质。 */
val LocalPageBackdrop = staticCompositionLocalOf<LayerBackdrop?> { null }

/** 弹层模糊所需的背景绘制与透明底色。 */
@Immutable
class PanelBlur(val backgroundModifier: Modifier, val backgroundColor: Color)

/** 读取当前页面背景并生成 COUI 弹窗材质；关闭模糊或设备不支持时返回 null。 */
@Composable
fun rememberPanelBlur(style: (isDark: Boolean) -> MaterialBlurStyle = MaterialBlurDefaults::dialog): PanelBlur? {
    val backdrop = LocalPageBackdrop.current ?: return null
    val prefs = LocalUiPrefs.current
    if (!prefs.materialBlur || !isRuntimeShaderSupported()) return null
    val isDark = COUITheme.colorScheme.isDark
    return remember(backdrop, isDark, style) {
        PanelBlur(
            backgroundModifier = Modifier.couiMaterialBlur(backdrop = backdrop, style = style(isDark)),
            backgroundColor = Color.Transparent,
        )
    }
}

/** 页面内容布局信息：内边距、顶栏滚动行为与用于模糊的 backdrop。 */
@Immutable
class HuiniaoPageScope(
    val contentPadding: PaddingValues,
    val scrollBehavior: ScrollBehavior,
    val backdrop: LayerBackdrop?,
)

enum class HuiniaoTopBarStyle { Large, Small }

/**
 * 记录整页内容的 backdrop；不支持 RuntimeShader（Android 12L 以下）时返回 null，
 * 顶栏、底栏和弹层会自动回退为 COUI 的不透明材质。
 */
@Composable
fun rememberPageBackdrop(enabled: Boolean = true): LayerBackdrop? {
    val prefs = LocalUiPrefs.current
    if (!enabled || !prefs.materialBlur || !isRuntimeShaderSupported()) return null
    val surfaceColor = COUITheme.colorScheme.backgroundWithCard
    return rememberLayerBackdrop {
        drawRect(surfaceColor)
        drawContent()
    }
}

/** 菜单/下拉/弹层的 COUI 17 材质模糊提供器。 */
@Composable
fun rememberPopupBlur(backdrop: LayerBackdrop?): MaterialBlurProvider? {
    if (backdrop == null || !isRuntimeShaderSupported()) return null
    return remember(backdrop) {
        MaterialBlurProvider { spec, shape -> Modifier.couiMaterialBlur(backdrop, spec.toStyle(), shape) }
    }
}

/** 底栏/悬浮控件的 view blur 提供器，让材质透出页面内容。 */
@Composable
fun rememberBottomMaterialBackdrop(backdrop: LayerBackdrop?): MaterialBackdropProvider? {
    if (backdrop == null || !isRuntimeShaderSupported()) return null
    return remember(backdrop) {
        MaterialBackdropProvider { spec, shape -> Modifier.couiViewBlur(backdrop, spec.toStyle(), shape) }
    }
}

private fun MaterialBlurSpec.toStyle() = MaterialBlurStyle(
    blurRadiusPx = blurRadiusPx,
    mixColor = mixColor,
    blendColor = blendColor,
    blendMode = when (blendMode) {
        MaterialBlurBlendMode.Overlay -> MaterialBlendMode.Overlay
        MaterialBlurBlendMode.ColorDodge -> MaterialBlendMode.ColorDodge
        MaterialBlurBlendMode.GlowOverlay -> MaterialBlendMode.GlowOverlay
        MaterialBlurBlendMode.GlowColorDodge -> MaterialBlendMode.GlowColorDodge
    },
)

private fun MaterialBackdropSpec.toStyle() = ViewBlurStyle(
    blurRadiusPx = blurRadiusPx,
    layer1 = layer1,
    mode1 = mode1,
    layer2 = layer2,
    mode2 = mode2,
)

/**
 * 应用统一页面骨架：COUI Scaffold + 可折叠顶栏（condensed-light 模糊光晕）+ 页面记录，
 * 并在内容层提供 popup 模糊，让菜单与底部面板透过 COUI 17 材质看到页面。
 */
@Composable
fun HuiniaoPageScaffold(
    title: String,
    modifier: Modifier = Modifier,
    backdrop: LayerBackdrop? = rememberPageBackdrop(),
    subtitle: String = "",
    onBack: (() -> Unit)? = null,
    onTitleClick: (() -> Unit)? = null,
    topBarStyle: HuiniaoTopBarStyle = HuiniaoTopBarStyle.Large,
    showTopBar: Boolean = true,
    titleColor: Color = Color.Unspecified,
    actions: @Composable RowScope.() -> Unit = {},
    searchState: TopAppBarSearchState? = null,
    topBarBottomContent: @Composable () -> Unit = {},
    snackbarHostState: SnackbarHostState? = null,
    bottomBar: @Composable () -> Unit = {},
    overlayContent: @Composable () -> Unit = {},
    content: @Composable (HuiniaoPageScope) -> Unit,
) {
    val scrollBehavior = COUIScrollBehavior()
    val popupBlur = rememberPopupBlur(backdrop)
    val bottomBlur = rememberBottomMaterialBackdrop(backdrop)
    val colors = COUITheme.colorScheme
    val navigationIcon: @Composable () -> Unit = {
        if (onBack != null) {
            IconButton(onClick = onBack) {
                Icon(AppIcons.ArrowBack, t("返回", "Back"))
            }
        }
    }
    val glow: (@Composable BoxScope.() -> Unit)? = if (backdrop != null) {
        {
            TopAppBarGlow(
                backdrop = backdrop,
                scrollOffsetPx = scrollBehavior.glowScrollOffsetPx(),
                isDark = colors.isDark,
                baseColor = colors.backgroundWithCard,
                enabled = true,
            )
        }
    } else {
        null
    }
    val barColor = if (backdrop != null) Color.Transparent else colors.backgroundWithCard
    val resolvedTitleColor = if (titleColor == Color.Unspecified) colors.labelPrimary else titleColor
    BackHandler(enabled = onBack != null) { onBack?.invoke() }
    Scaffold(
        modifier = modifier,
        topBar = {
            if (showTopBar) {
                when (topBarStyle) {
                    HuiniaoTopBarStyle.Small -> if (onTitleClick != null) {
                        ClickableSmallTopAppBar(
                            title = title,
                            subtitle = subtitle,
                            color = barColor,
                            titleColor = resolvedTitleColor,
                            glow = glow,
                            navigationIcon = navigationIcon,
                            actions = actions,
                            onTitleClick = onTitleClick,
                        )
                    } else {
                        SmallTopAppBar(
                            title = title,
                            subtitle = subtitle,
                            color = barColor,
                            titleColor = resolvedTitleColor,
                            scrollBehavior = scrollBehavior,
                            glow = glow,
                            navigationIcon = navigationIcon,
                            actions = actions,
                            bottomContent = topBarBottomContent,
                        )
                    }

                    else -> TopAppBar(
                        title = title,
                        subtitle = subtitle,
                        color = barColor,
                        titleColor = resolvedTitleColor,
                        largeTitleColor = resolvedTitleColor,
                        scrollBehavior = scrollBehavior,
                        glow = glow,
                        navigationIcon = navigationIcon,
                        actions = actions,
                        searchState = searchState,
                        bottomContent = topBarBottomContent,
                    )
                }
            }
        },
        bottomBar = {
            CompositionLocalProvider(
                LocalPopupMaterialBlur provides popupBlur,
                LocalMaterialBackdrop provides bottomBlur,
            ) { bottomBar() }
        },
        snackbarHost = {
            if (snackbarHostState != null) SnackbarHost(state = snackbarHostState)
        },
        popupHost = {
            CompositionLocalProvider(LocalPageBackdrop provides backdrop) {
                overlayContent()
            }
            COUIPopupHost()
        },
    ) { innerPadding ->
        val hostBottom = LocalPageBottomPadding.current
        val navBottom = WindowInsets.navigationBars.asPaddingValues().calculateBottomPadding()
        val contentPadding = remember(innerPadding, hostBottom, navBottom) {
            PageContentPadding(innerPadding, hostBottom, navBottom)
        }
        val scope = remember(contentPadding, scrollBehavior, backdrop) {
            HuiniaoPageScope(contentPadding, scrollBehavior, backdrop)
        }
        Box(
            Modifier
                .fillMaxSize()
                .then(if (backdrop != null) Modifier.layerBackdrop(backdrop) else Modifier),
        ) {
            CompositionLocalProvider(
                LocalPageBackdrop provides backdrop,
                LocalPopupMaterialBlur provides popupBlur,
            ) {
                content(scope)
            }
        }
    }
}

private class PageContentPadding(
    private val inner: PaddingValues,
    private val hostBottom: Dp,
    private val navBottom: Dp,
) : PaddingValues {
    override fun calculateLeftPadding(layoutDirection: LayoutDirection): Dp =
        inner.calculateLeftPadding(layoutDirection)

    override fun calculateTopPadding(): Dp = inner.calculateTopPadding() + 12.dp

    override fun calculateRightPadding(layoutDirection: LayoutDirection): Dp =
        inner.calculateRightPadding(layoutDirection)

    override fun calculateBottomPadding(): Dp = max(inner.calculateBottomPadding(), max(hostBottom, navBottom))
}

/** 页面列表统一使用 COUI 的弹性滑动、边缘震动和滚动条。 */
@Composable
fun Modifier.pageScroll(scope: HuiniaoPageScope): Modifier {
    val prefs = LocalUiPrefs.current
    return this
        .then(if (prefs.scrollHaptic) Modifier.scrollEndHaptic() else Modifier)
        .overScrollVertical()
        .nestedScroll(scope.scrollBehavior.nestedScrollConnection)
        .fillMaxSize()
}

@Composable
fun HuiniaoPageList(
    scope: HuiniaoPageScope,
    modifier: Modifier = Modifier,
    listState: LazyListState = rememberLazyListState(),
    contentPadding: PaddingValues? = null,
    content: LazyListScope.() -> Unit,
) {
    val padding = contentPadding ?: scope.contentPadding
    Box(modifier.fillMaxSize()) {
        LazyColumn(
            state = listState,
            modifier = Modifier.pageScroll(scope),
            contentPadding = padding,
            flingBehavior = rememberCOUIFlingBehavior(),
        ) {
            content()
            item(key = "page_tail") { Spacer(Modifier.height(32.dp)) }
        }
        VerticalScrollBar(
            adapter = rememberScrollBarAdapter(listState),
            modifier = Modifier.align(Alignment.CenterEnd).fillMaxHeight(),
            trackPadding = padding,
        )
    }
}
