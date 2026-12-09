package com.irvingwu.huiniaotable.ui

import android.annotation.SuppressLint
import android.graphics.Bitmap
import android.net.Uri
import android.webkit.CookieManager
import android.webkit.WebResourceError
import android.webkit.WebResourceRequest
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.runtime.*
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.irvingwu.huiniaotable.data.AppState
import com.irvingwu.huiniaotable.data.ImportDiff
import com.irvingwu.huiniaotable.data.ImportMode
import com.irvingwu.huiniaotable.data.withCourseIds
import androidx.compose.ui.text.font.FontWeight
import com.irvingwu.huiniaotable.data.KbParser
import com.irvingwu.huiniaotable.data.ParseException
import com.irvingwu.huiniaotable.data.PortalSession
import com.irvingwu.huiniaotable.data.PortalSource
import com.irvingwu.huiniaotable.data.PortalSync
import com.irvingwu.huiniaotable.data.TimetableRepository
import com.irvingwu.huiniaotable.data.TimetableFile
import com.irvingwu.huiniaotable.t
import com.irvingwu.huiniaotable.ui.components.HuiniaoDialog
import com.irvingwu.huiniaotable.ui.components.HuiniaoPageScaffold
import com.irvingwu.huiniaotable.ui.components.HuiniaoTopBarStyle
import com.irvingwu.huiniaotable.ui.icons.AppIcons
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import org.json.JSONObject
import org.json.JSONTokener
import io.github.suqi8.coui.kmp.basic.*
import io.github.suqi8.coui.kmp.layout.DialogButtonBar
import io.github.suqi8.coui.kmp.layout.DialogButtonBarAction
import io.github.suqi8.coui.kmp.preference.ArrowPreference
import io.github.suqi8.coui.kmp.preference.PreferenceCategory
import io.github.suqi8.coui.kmp.preference.PreferenceCategoryMarginStartType
import io.github.suqi8.coui.kmp.theme.COUITheme

@SuppressLint("SetJavaScriptEnabled")
@Composable
fun WebImportScreen(state: AppState, onBack: () -> Unit, onSave: suspend (KbParser.Parsed, String, ImportMode, PortalSession?) -> Unit) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    var address by rememberSaveable { mutableStateOf(state.jwxtBaseUrl) }
    var site by rememberSaveable { mutableStateOf<String?>(null) }
    var host by remember { mutableStateOf("") }
    var pageUrl by rememberSaveable { mutableStateOf("") }
    var browser by remember { mutableStateOf<WebView?>(null) }
    var loading by remember { mutableStateOf(false) }
    var busy by remember { mutableStateOf(false) }
    var error by remember { mutableStateOf<String?>(null) }
    var preview by remember { mutableStateOf<KbParser.Parsed?>(null) }
    var session by remember { mutableStateOf<PortalSession?>(null) }
    fun read(parse: () -> KbParser.Parsed) {
        busy = true
        error = null
        scope.launch {
            try { preview = withContext(Dispatchers.IO) { parse() } }
            catch (cancel: CancellationException) { throw cancel }
            catch (failure: Exception) { error = failure.localizedMessage ?: t("无法读取课表", "Could not read timetable") }
            finally { busy = false }
        }
    }
    val picker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) read {
            session = null
            context.contentResolver.openInputStream(uri)?.use { TimetableFile.parse(it) }
                ?: error(t("文件无法打开", "Could not open file"))
        }
    }
    fun back() {
        when {
            busy -> Unit
            preview != null -> preview = null
            browser?.canGoBack() == true -> browser?.goBack()
            site != null -> { site = null; error = null }
            else -> onBack()
        }
    }
    BackHandler { back() }
    HuiniaoPageScaffold(
        title = if (site == null) t("导入课表", "Import timetable") else t("教务网页", "School portal"),
        subtitle = if (site != null) host else "",
        onBack = ::back,
        topBarStyle = HuiniaoTopBarStyle.Small,
        overlayContent = {
            preview?.let { parsed ->
                val schedule = remember(parsed) { parsed.schedule.withCourseIds() }
                val existing = state.timetable?.courses.orEmpty()
                val diff = remember(parsed, existing) { ImportDiff.of(existing, schedule.courses) }
                fun save(mode: ImportMode) {
                    busy = true
                    scope.launch {
                        try { onSave(parsed, site?.let { Uri.parse(it).buildUpon().clearQuery().fragment(null).build().toString() }.orEmpty(), mode, session); onBack() }
                        catch (cancel: CancellationException) { throw cancel }
                        catch (failure: Exception) { error = failure.localizedMessage; preview = null }
                        finally { busy = false }
                    }
                }
                HuiniaoDialog(show = true, title = t("核对导入结果", "Review import"), onDismissRequest = { if (!busy) preview = null }) {
                    val names = schedule.courses.map { it.name }.distinct()
                    Column(Modifier.fillMaxWidth().padding(horizontal = 24.dp).padding(bottom = 18.dp)) {
                        Text(t("${names.size} 门课程、${schedule.courses.size} 个时段、至第 ${schedule.lastTeachingWeek} 周",
                            "${names.size} courses, ${schedule.courses.size} slots, through week ${schedule.lastTeachingWeek}"), fontWeight = FontWeight.Medium)
                        if (existing.isNotEmpty()) Text(
                            t("与当前课表相比：新增 ${diff.added}、移除 ${diff.removed}、不变 ${diff.kept}" + if (diff.manualKept > 0) "、手动课程 ${diff.manualKept} 门保留" else "",
                                "Compared with now: ${diff.added} new, ${diff.removed} removed, ${diff.kept} unchanged" + if (diff.manualKept > 0) ", ${diff.manualKept} manual kept" else ""),
                            color = COUITheme.colorScheme.labelSecondaryVariant, modifier = Modifier.padding(top = 4.dp),
                        )
                        Column(Modifier.padding(vertical = 8.dp).heightIn(max = 260.dp).verticalScroll(rememberScrollState()), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            schedule.courses.forEach { c ->
                                Column {
                                    val firstLine = listOfNotNull(c.dayText, c.slotText, c.weekText).joinToString(" ")
                                    val secondLine = listOfNotNull(c.teacher, c.room, c.attribute).joinToString(t("、", ", "))
                                    Text(c.name, fontWeight = FontWeight.Medium)
                                    Text(
                                        if (secondLine.isEmpty()) firstLine else "$firstLine${t("、", ", ")}$secondLine",
                                        style = COUITheme.textStyles.bodyS, color = COUITheme.colorScheme.labelSecondaryVariant)
                                }
                            }
                            if (schedule.unscheduled.isNotEmpty()) Text(t("另有 ${schedule.unscheduled.size} 门无课表课程", "${schedule.unscheduled.size} unscheduled courses"),
                                style = COUITheme.textStyles.bodyS, color = COUITheme.colorScheme.labelSecondaryVariant)
                        }
                        if (existing.isNotEmpty()) Text(t("更新当前课表会保留手动添加的课程，以及未变化课程的调课记录。", "Updating keeps manually added classes and moves of unchanged classes."),
                            style = COUITheme.textStyles.bodyS, color = COUITheme.colorScheme.labelSecondaryVariant)
                        if (existing.isNotEmpty()) TextButton(text = t("另存为新课表（换学期）", "Save as new timetable (new term)"), enabled = !busy,
                            onClick = { save(ImportMode.NewTimetable) }, modifier = Modifier.fillMaxWidth())
                    }
                    DialogButtonBar(
                        negative = DialogButtonBarAction(text = t("取消", "Cancel"), enabled = !busy, onClick = { preview = null }),
                        positive = DialogButtonBarAction(
                            text = if (existing.isEmpty()) t("导入", "Import") else t("更新当前课表", "Update current"),
                            enabled = !busy,
                            recommended = true,
                            onClick = { save(ImportMode.UpdateActive) },
                        ),
                    )
                }
            }
        },
    ) { page ->
        Column(Modifier.fillMaxSize().padding(page.contentPadding)) {
            error?.let { Text(it, color = COUITheme.colorScheme.error, modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)) }
            val target = site
            if (target == null) Column(Modifier.fillMaxWidth().verticalScroll(rememberScrollState()).padding(horizontal = 16.dp)) {
                PreferenceCategory(
                    title = t("学校教务系统", "School portal"),
                    marginStartType = PreferenceCategoryMarginStartType.Small,
                )
                Card(Modifier.fillMaxWidth()) {
                    Column(Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
                        TextField(value = address, onValueChange = { address = it }, singleLine = true,
                            modifier = Modifier.fillMaxWidth(), label = t("学校网址", "School URL"), useLabelAsPlaceholder = false,
                            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Uri))
                        Text(t("登录后打开学期课表，再读取当前页面。", "Sign in and open the semester timetable before reading the page."),
                            style = COUITheme.textStyles.bodyM, color = COUITheme.colorScheme.labelSecondaryVariant)
                        TextButton(text = t("打开教务网页", "Open school portal"), colors = ButtonDefaults.textButtonColorsPrimary(), enabled = address.isNotBlank() && !busy,
                            onClick = {
                                val input = address.trim()
                                val uri = Uri.parse(if ("://" in input) input else "https://$input")
                                if (uri.scheme != "https" || uri.host.isNullOrBlank() || uri.userInfo != null) {
                                    error = t("请输入学校的 HTTPS 网址；旧版 HTTP 系统可用文件导入。", "Enter an HTTPS URL, or import a file from an HTTP-only portal.")
                                } else { error = null; host = uri.host.orEmpty(); site = uri.toString() }
                            }, modifier = Modifier.fillMaxWidth())
                    }
                }
                PreferenceCategory(
                    title = t("本地文件", "Local file"),
                    marginStartType = PreferenceCategoryMarginStartType.Small,
                )
                Card(Modifier.fillMaxWidth()) {
                    ArrowPreference(title = t("选择课表文件", "Choose a timetable file"), summary = "HTML / XLSX",
                        startAction = { PreferenceIcon(AppIcons.FileUpload) },
                        enabled = !busy, onClick = { picker.launch(arrayOf("text/html", "application/xhtml+xml", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "application/vnd.ms-excel")) })
                }
            } else {
                AndroidView(modifier = Modifier.fillMaxWidth().weight(1f), factory = { ctx ->
                    WebView(ctx).apply {
                        settings.javaScriptEnabled = true
                        settings.domStorageEnabled = true
                        settings.allowFileAccess = false
                        settings.allowContentAccess = false
                        settings.useWideViewPort = true
                        settings.loadWithOverviewMode = true
                        webViewClient = object : WebViewClient() {
                            override fun onPageStarted(view: WebView, url: String?, favicon: Bitmap?) {
                                pageUrl = url.orEmpty(); host = url?.let { Uri.parse(it).host }.orEmpty(); loading = true; error = null
                            }
                            override fun onPageFinished(view: WebView, url: String?) { pageUrl = url.orEmpty(); loading = false }
                            override fun onReceivedError(view: WebView, request: WebResourceRequest, failure: WebResourceError) {
                                if (request.isForMainFrame) { error = failure.description.toString(); loading = false }
                            }
                        }
                        browser = this
                        restoreSavedLogin(target)
                        loadUrl(target)
                    }
                }, onRelease = { browser = null; it.stopLoading(); it.destroy() })
                val semesterUrl = qiangzhiSemesterUrl(pageUrl)
                Row(Modifier.fillMaxWidth().padding(12.dp), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (semesterUrl != null) TextButton(text = t("打开学期课表", "Open semester timetable"), enabled = !loading && !busy && browser != null,
                        modifier = Modifier.weight(1f), onClick = { browser?.loadUrl(semesterUrl) })
                    TextButton(text = t("读取当前课表", "Read timetable"), colors = ButtonDefaults.textButtonColorsPrimary(), enabled = !loading && !busy && browser != null,
                        modifier = Modifier.weight(1f), onClick = {
                            busy = true
                            browser?.evaluateJavascript(CAPTURE_TABLES) { raw ->
                                val capture = (JSONTokener(raw).nextValue() as? String)?.let { runCatching { JSONObject(it) }.getOrNull() }
                                val source = PortalSource.fromJson(capture?.optJSONObject("source"))
                                val cookies = source?.let { CookieManager.getInstance().getCookie(it.url) }
                                val login = if (source != null && source.isSecure && !cookies.isNullOrBlank()) PortalSession(source, cookies, "") else null
                                read {
                                    val html = capture?.optString("html")
                                    require(!html.isNullOrEmpty()) { t("未找到可读取的课表，请打开学期课表或导入导出文件。", "Open the semester timetable or import an exported file.") }
                                    val (parsed, latest) = wholeTerm(KbParser.parse(html), login)
                                    session = latest
                                    parsed
                                }
                            }
                        })
                }
            }
        }
    }
}

/**
 * 强智「周次」选了某一周时，页面上只有那一周的课。这时用网页的登录 Cookie 重新请求「(全部)」周次的整学期课表；
 * 做不到（HTTP 页面、没有 Cookie、会话过期）就报错，绝不只导入一周。
 */
private fun wholeTerm(parsed: KbParser.Parsed, login: PortalSession?): Pair<KbParser.Parsed, PortalSession?> {
    val week = parsed.filteredWeek ?: return parsed to login
    val hint = t("当前页面只显示第 $week 周的课。请在「周次」里选「(全部)」后再读取。", "This page only shows week $week. Choose \"(全部)\" (all weeks) and read again.")
    return when (val outcome = login?.let { PortalSync.fetch(it) }) {
        is PortalSync.Outcome.Success -> outcome.parsed to login.copy(cookies = outcome.cookies.ifBlank { login.cookies })
        PortalSync.Outcome.Expired -> throw ParseException(t("登录已过期，请重新登录后再读取。", "Your sign-in expired. Sign in again and read.") )
        is PortalSync.Outcome.Failed -> throw ParseException(outcome.message + "\n" + hint)
        null -> throw ParseException(hint)
    }
}

/** WebView 里没有该站点的 Cookie 时，用本机加密保存的登录会话恢复，免去重新登录。 */
private fun restoreSavedLogin(url: String) {
    val manager = CookieManager.getInstance()
    if (!manager.getCookie(url).isNullOrBlank()) return
    TimetableRepository.savedCookiesFor(url)?.split(';')?.map { it.trim() }?.filter { '=' in it }?.forEach { manager.setCookie(url, it) }
}

/** 强智登录后默认落在「我的桌面」，这里直接给出真正的学期理论课表地址。 */
private fun qiangzhiSemesterUrl(url: String): String? {
    val uri = Uri.parse(url)
    if (uri.host.isNullOrBlank() || !uri.path.orEmpty().contains("/jsxsd", ignoreCase = true)) return null
    val target = uri.buildUpon().path("/jsxsd/xskb/xskb_list.do").clearQuery().fragment(null).build().toString()
    return target.takeIf { uri.toString().substringBefore('#') != it }
}

private const val CAPTURE_TABLES = """
(function() {
  const parts = [];
  let source = null;
  function collect(doc) {
    if (!source && doc.querySelector('table#timetable, div.kbcontent, select[name=zc], select[name=xnxq01id]')) {
      const select = doc.querySelector('select[name=zc], select[name=xnxq01id]');
      const form = (select && select.form) || doc.getElementById('Form1');
      if (form) {
        const fields = {};
        for (const [key, value] of new FormData(form)) if (typeof value === 'string') fields[key] = value;
        source = { url: form.action || doc.URL, method: (form.method || 'get').toUpperCase(), fields };
      } else source = { url: doc.URL, method: 'GET', fields: {} };
    }
    for (const el of doc.querySelectorAll('table,select')) {
      if (el.parentElement?.closest('table') && el.tagName === 'TABLE') continue;
      if (el.tagName === 'SELECT') {
        const copy = el.cloneNode(true);
        Array.from(copy.options).forEach((o, i) => o.toggleAttribute('selected', el.options[i].selected));
        parts.unshift(copy.outerHTML);
      } else parts.push(el.outerHTML);
    }
    for (const frame of doc.querySelectorAll('iframe,frame')) {
      try { if (frame.contentDocument) collect(frame.contentDocument); } catch (_) {}
    }
  }
  collect(document);
  return JSON.stringify({ html: parts.join(''), source });
})()
"""
