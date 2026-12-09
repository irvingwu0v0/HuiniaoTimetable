package com.irvingwu.huiniaotable.ui.theme

import android.os.Build
import androidx.compose.foundation.isSystemInDarkTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.unit.Density
import com.irvingwu.huiniaotable.data.ThemeMode
import com.irvingwu.huiniaotable.data.UiPrefs
import io.github.suqi8.coui.kmp.theme.COUITheme
import io.github.suqi8.coui.kmp.theme.ColorSchemeMode
import io.github.suqi8.coui.kmp.theme.LocalContentColor
import io.github.suqi8.coui.kmp.theme.ThemeController
import io.github.suqi8.coui.kmp.effect.LocalCOUIMaterialEffectEnabled
import io.github.suqi8.coui.kmp.squircle.LocalSquircleEnabled

/** 当前的个性化设置，课表等组件据此决定密度、卡片样式、时间格式。 */
val LocalUiPrefs = staticCompositionLocalOf { UiPrefs() }

/**
 * 应用主题：COUI 17 色彩引擎。
 *
 * - 壁纸取色（Android 12+）：读取系统 Monet 动态色；
 * - 关闭壁纸取色：以用户选择的强调色为种子生成整套浅 / 深色方案；
 * - 字号缩放叠加在系统字号之上。
 */
@Composable
fun HuiniaoTimetableTheme(
    prefs: UiPrefs = UiPrefs(),
    content: @Composable () -> Unit,
) {
    val dark = when (prefs.themeMode) {
        ThemeMode.System -> isSystemInDarkTheme()
        ThemeMode.Light -> false
        ThemeMode.Dark -> true
    }
    val wallpaper = prefs.dynamicColor && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S
    val controller = remember(dark, wallpaper, prefs.accent) {
        ThemeController(
            colorSchemeMode = when {
                wallpaper && dark -> ColorSchemeMode.MonetDark
                wallpaper -> ColorSchemeMode.MonetLight
                dark -> ColorSchemeMode.MonetDark
                else -> ColorSchemeMode.MonetLight
            },
            keyColor = if (wallpaper) null else Color(prefs.accent.toInt()),
            isDark = dark,
        )
    }
    val density = LocalDensity.current
    val scaled = remember(density, prefs.textScale) {
        Density(density.density, density.fontScale * prefs.textScale)
    }

    val hardwareAccelerated = LocalView.current.isHardwareAccelerated
    COUITheme(controller = controller) {
        CompositionLocalProvider(
            LocalDensity provides scaled,
            LocalUiPrefs provides prefs,
            LocalContentColor provides COUITheme.colorScheme.labelPrimary,
            LocalSquircleEnabled provides (prefs.squircle && hardwareAccelerated && Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU),
            LocalCOUIMaterialEffectEnabled provides (prefs.materialBlur && hardwareAccelerated),
            content = content,
        )
    }
}
