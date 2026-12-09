package com.irvingwu.huiniaotable.ui

import androidx.compose.foundation.Image
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.unit.dp
import com.irvingwu.huiniaotable.R
import com.irvingwu.huiniaotable.t
import com.irvingwu.huiniaotable.ui.components.HuiniaoPageScope
import io.github.suqi8.coui.kmp.basic.EmptyState
import io.github.suqi8.coui.kmp.basic.TextButton

/** 空课表：导入是主路径，手动建课是次要入口（学校不适配、实验课漏导时）。 */
@Composable
fun EmptySchedulePlaceholder(
    scope: HuiniaoPageScope,
    hasData: Boolean,
    onImport: () -> Unit,
    onCreate: (() -> Unit)? = null,
) {
    Box(Modifier.fillMaxSize().padding(scope.contentPadding)) {
        Column(
            Modifier.fillMaxSize().padding(horizontal = 24.dp).testTag("empty_schedule"),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = androidx.compose.foundation.layout.Arrangement.Center,
        ) {
            EmptyState(
                title = if (hasData) t("暂无排课", "No scheduled classes") else t("导入你的课表", "Import your timetable"),
                subtitle = t("从学校教务网页或本地课表文件导入，也可以手动添加课程。", "Use your school's timetable page or a saved file, or add classes yourself."),
                actionText = t("导入课表", "Import timetable"),
                onActionClick = onImport,
                modifier = Modifier.fillMaxWidth().testTag("empty_import"),
                illustration = {
                    Image(painterResource(R.drawable.ic_app_logo), null, Modifier.size(96.dp))
                },
            )
            if (onCreate != null) {
                Spacer(Modifier.height(4.dp))
                TextButton(
                    text = t("手动添加课程", "Add a class manually"),
                    onClick = onCreate,
                    modifier = Modifier.testTag("empty_create"),
                )
            }
        }
    }
}
