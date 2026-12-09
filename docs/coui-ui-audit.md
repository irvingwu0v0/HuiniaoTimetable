# COUI 全量 UI 审查清单

> 目标：全应用只保留 COUI / ColorOS 17 设计语言，不残留 Miuix、Material You 或自绘的非规范控件。
> 状态：✅ 已完成　🟡 进行中　⬜ 待处理
> 审查范围：每个页面、每个弹窗/底部面板、桌面小组件、资源文件、动画、模糊、图标、间距。

## 0. 全局规范

| 项目 | 状态 | 说明 |
| --- | --- | --- |
| 页面骨架统一 `HuiniaoPageScaffold` | ✅ | 顶栏、模糊光晕、内容 padding、系统返回统一 |
| 系统返回不退出应用 | ✅ | `HuiniaoPageScaffold` 内统一 `BackHandler(onBack)` |
| 顶栏 `TopAppBar` / `SmallTopAppBar` | ✅ | 不使用自定义标题栏 |
| 底部悬浮导航 `FloatingNavigationBar` | ✅ | 主 Tab 使用 COUI 悬浮底栏与模糊 |
| 页面滚动 | ✅ | `pageScroll` + COUI 弹性/边缘震动/滚动条 |
| 弹窗按钮条 | ✅ | 全部对话框统一 `DialogButtonBar`；调休弹窗自绘按钮已移除 |
| 输入弹窗 | ✅ | `HuiniaoInputDialog`（Overlay + COUI 材质） |
| 单选弹窗 | ✅ | `RadioButtonPreference` + 24dp 标题 / 8dp 行内容边距 |
| 底部面板 | ✅ | `HuiniaoBottomSheet`；内容边距改为 COUI 示例的 16dp |
| 弹窗模糊 | ✅ | `overlayContent` 记录页面背景，Dialog / BottomSheet / InputDialog 均接 `couiMaterialBlur` |
| 背景记录 | ✅ | 所有页面弹窗进入 `HuiniaoPageScaffold.overlayContent`；AppRoot 全局弹窗使用根 backdrop |
| 动画弹簧 | ✅ | Tab、子页面、周切换、情境栏、颜色选择均使用 COUI 动画 |
| 图标 | ✅ | 应用与小组件统一 `AppIcons` / COUI 图标 |
| 文案层级 | ✅ | 普通正文改用 `COUITheme.textStyles`；仅课表紧凑方块保留适配字号 |
| 颜色令牌 | ✅ | 使用 `COUITheme.colorScheme`；色板改为 `ColorSwatchPicker` |
| Material / Miuix 残留 | ✅ | 代码、依赖、资源均无 Material You / Miuix 引用 |

## 1. AppRoot / 主导航

| 项目 | 状态 | 说明 |
| --- | --- | --- |
| 加载态进度圈 | ✅ | `CircularProgressIndicator` |
| 主 Tab 切换动画 | ✅ | `couiSpring` 位移 + 淡入淡出 |
| 底部导航模糊 | ✅ | `LocalMaterialBackdrop` + `rememberBottomMaterialBackdrop` |
| Snackbar | ✅ | COUI `SnackbarHost` |
| 子页面切换动画 | ✅ | 方向性滑入滑出 |
| 子页面返回 | ✅ | Scaffold 统一 BackHandler |
| 日历同步弹窗 | ✅ | 模糊 OverlayDialog + `DialogButtonBar`（含破坏性 neutral 操作） |
| 恢复备份确认框 | ✅ | 已使用 `ConfirmDialog` |
| 开学日期弹窗 | ✅ | 已使用 COUI `DialogButtonBar` |

## 2. 课表页 ScheduleTab

| 项目 | 状态 | 说明 |
| --- | --- | --- |
| 标题栏收起样式 | ✅ | `SmallTopAppBar` + glow |
| 标题点击切换周次 | ✅ | 粗体「Week N」+ 下箭头（`ClickableSmallTopAppBar`）直接打开周次弹窗，副标题只显示课表名 |
| 非本周提示 | ✅ | 情境栏提示「正在查看第 N 周」，附「回到本周」操作 |
| 撤销/重做入口 | ✅ | 收进「更多」菜单，顶栏仅保留视图切换与更多 |
| 标题栏/课表重叠 | ✅ | 内容应用 `contentPadding` |
| 情境栏位置 | ✅ | 移入内容区，避免与标题栏重叠 |
| 情境栏材质 | ✅ | COUI `TopTips` + `couiMaterialBlur` |
| 情境栏动画 | ✅ | `AnimatedContent` + `couiSpring` |
| 情境栏间距 | ✅ | 16dp 内容边距 + TopTips 规范内边距 |
| 多选操作栏 | ✅ | COUI 材质 + 16dp 页面边距 + 三图标操作 |
| 周/日切换动画 | ✅ | 方向滑动 + 淡入淡出 |
| 左右滑动翻周 | ✅ | 水平拖动手势 |
| 周课表不滚动 | ✅ | 按剩余高度均分节次 |
| 课程方块动态高度 | ✅ | `maxHeight / periods`，空间不足自动压缩 |
| 课程方块长按拖动 | ✅ | 保留交互与落点预览 |
| 课程方块样式 | ✅ | COUI 颜色令牌与连续圆角；紧凑字号按块高自适应 |
| 星期表头 | ✅ | 今日高亮、休/班标记与 COUI 间距 |
| 日视图课程卡 | ✅ | 已改为 COUI `Card` |
| 课程详情底部面板 | ✅ | `HuiniaoBottomSheet` + `TopTips` + 信息 Card + 操作 Card |
| 课程编辑器 | ✅ | 标签常驻、16dp 面板边距、COUI Chip/Stepper/`ColorSwatchPicker` |
| 周次选择弹窗 | ✅ | COUI Chip + 日历图标标记本周 + TopTips + `DialogButtonBar`，不使用圆点标记 |
| 批量颜色弹窗 | ✅ | 模糊 `HuiniaoDialog` + `ColorSwatchPicker` + `DialogButtonBar` |
| 删除确认 | ✅ | `ConfirmDialog` + `DialogButtonBar` |

## 3. 课程页 CoursesScreen

| 项目 | 状态 | 说明 |
| --- | --- | --- |
| 顶栏搜索 | ✅ | `TopAppBarSearchBar` |
| 分组列表 | ✅ | `PreferenceCategory + Card + CardListGroup` |
| 课程行 | ✅ | `BasicComponent` + 色条 + 节次/教室/周次小图标 + COUI 箭头 |
| 无课表课程 | ✅ | `BasicComponent` + 教师/教学班/周次等小图标 |
| 添加/撤销按钮 | ✅ | COUI `TextButton` |
| 空态 | ✅ | `EmptyState` |

## 4. 设置页 SettingsScreen

| 项目 | 状态 | 说明 |
| --- | --- | --- |
| 大标题首页 | ✅ | 与课程页一致的 `HuiniaoTopBarStyle.Large` |
| 分组卡片 | ✅ | `PreferenceCategory + Card + CardListGroup` |
| 开关/箭头/步进 | ✅ | COUI Preference 组件 |
| 关于卡片 | ✅ | COUI `BasicComponent` |
| 隐私说明 | ✅ | COUI `BasicComponent` |
| 清空确认 | ✅ | `ConfirmDialog` |

## 5. 外观页 AppearanceScreen

| 项目 | 状态 | 说明 |
| --- | --- | --- |
| 预览卡 | ✅ | COUI Card + 课程卡片实例预览 |
| 主题模式 | ✅ | `SegmentButton` |
| 壁纸取色/开关 | ✅ | `SwitchPreference` |
| 强调色 | ✅ | COUI `ColorSwatchPicker`，按 4 色分组，动画选择环 |
| 字号 | ✅ | `SegmentButton` |
| 视图/密度/卡片样式 | ✅ | COUI Preference |
| 模糊/震动/超椭圆开关 | ✅ | COUI Preference |

## 6. 课表管理 TimetablesScreen

| 项目 | 状态 | 说明 |
| --- | --- | --- |
| 课表列表 | ✅ | `ArrowPreference` |
| 行操作 | ✅ | 改为 COUI 弹出菜单（重命名/复制/删除） |
| 规模步进 | ✅ | `StepperPreference` |
| 新建按钮 | ✅ | COUI `TextButton` |
| 命名/重命名弹窗 | ✅ | `HuiniaoInputDialog` + 模糊材质 |
| 删除确认 | ✅ | `ConfirmDialog` |

## 7. 网页导入 WebImportScreen

| 项目 | 状态 | 说明 |
| --- | --- | --- |
| 网址输入 | ✅ | COUI `TextField` |
| 入口卡片 | ✅ | `Card` + `TextButton` |
| 本地文件入口 | ✅ | `ArrowPreference` |
| WebView 容器 | ✅ | 系统 WebView 仅承载教务页面；操作条使用 COUI TextButton |
| 预览弹窗 | ✅ | 模糊 `HuiniaoDialog` + 24dp 内容边距 + `DialogButtonBar` |
| 返回逻辑 | ✅ | WebView 历史优先，并接入系统返回 |

## 8. 节假日 HolidaysScreen

| 项目 | 状态 | 说明 |
| --- | --- | --- |
| 周末模式 | ✅ | `SegmentButton` |
| 地区/数据源 | ✅ | `OverlayDropdownPreference` / `ArrowPreference`，菜单接页面模糊 |
| 同步 | ✅ | `ArrowPreference` |
| 调休日网格 | ✅ | COUI Chip 网格，操作行统一 `ArrowPreference` |
| 自定义安排 | ✅ | `ArrowPreference` |
| 自定义日期弹窗 | ✅ | 内容 24dp 边距 + `DialogButtonBar` |
| 镜像地址弹窗 | ✅ | 内容 24dp 边距 + `DialogButtonBar` |
| 调休安排弹窗 | ✅ | COUI Chip + 两个 `ArrowPreference` 操作 + `DialogButtonBar` |

## 9. 作息时间 ClassTimesScreen

| 项目 | 状态 | 说明 |
| --- | --- | --- |
| 方案切换 Chip | ✅ | 16dp 水平边距 + COUI Chip 滚动区 |
| 节次列表 | ✅ | 16dp 行边距、COUI 分隔线与字号令牌 |
| 午休提示 | ✅ | COUI `TopTips` + 页面模糊材质 |
| 编辑页 | ✅ | COUI 表单/卡片 |
| 时间选择 | ✅ | 系统 `TimePickerDialog` 已替换为 COUI `TimePicker` 模糊底部面板 |
| 导入/导出弹窗 | ✅ | 模糊 `HuiniaoDialog` + 24dp 边距 + 常驻输入标签 |
| 删除方案确认 | ✅ | `ConfirmDialog` |

## 10. 调试页 DebugScreen

| 项目 | 状态 | 说明 |
| --- | --- | --- |
| 页面骨架/返回 | ✅ | Scaffold |
| 日志/操作按钮 | ✅ | COUI Button / Card + 16dp 卡片边距 |

## 11. 弹窗 / 底部面板 / 选择器

| 项目 | 状态 | 说明 |
| --- | --- | --- |
| 通用确认框 | ✅ | `DialogButtonBar` |
| 日期选择 | ✅ | COUI `NumberPicker` + `DialogButtonBar` |
| 时间选择 | ✅ | COUI `TimePicker`（时/分滚轮）+ `HuiniaoBottomSheet` |
| 单选对话框 | ✅ | `RadioButtonPreference` + `DialogButtonBar` |
| 分组单选 | ✅ | 16dp 分组标题 + `RadioButtonPreference` |
| 周次选择 | ✅ | COUI Chip + TopTips + `DialogButtonBar` |
| 课程详情 BottomSheet | ✅ | `TopTips` + 信息 Card + 操作 Card |
| 课程编辑 BottomSheet | ✅ | 常驻标签 + COUI 颜色/周次/节次控件 + 顶栏保存 |
| 日历同步弹窗 | ✅ | 模糊 OverlayDialog + COUI 按钮条 |
| 导入预览弹窗 | ✅ | 模糊 OverlayDialog + 可滚动预览 + COUI 按钮条 |

## 12. 桌面小组件

| 项目 | 状态 | 说明 |
| --- | --- | --- |
| 配色令牌 | ✅ | 已删除 v34 动态色资源，使用 COUI 令牌色 |
| 背景/圆角 | ✅ | COUI 卡片背景与连续圆角 |
| 课程行布局 | ✅ | COUI 图标 + 时间/教室 |
| 当前课程高亮 | ✅ | COUI 色令牌 |
| 预览布局 | ✅ | 与正式布局同步 |
| 不滚动/填满高度 | ✅ | RemoteViews 行高动态计算 |

## 13. 资源与残留

| 项目 | 状态 | 说明 |
| --- | --- | --- |
| `values-v34/widget_colors.xml` | ✅ | 已删除 |
| `values-night-v34/widget_colors.xml` | ✅ | 已删除 |
| `colors.xml` 模板色 | ✅ | 仅保留启动图标背景色 |
| `themes.xml` | ✅ | DeviceDefault，无 Material |
| drawable 背景 | ✅ | 小组件背景已换为 COUI 规范 |
| 图标资源 | ✅ | 小组件补齐位置/时间 vector 图标 |
| 硬编码颜色 | ✅ | 扫描无 Material 模板色 |
| 硬编码字号 | ✅ | 仅课表紧凑方块保留动态字号 |
| 自绘可点击 Row | ✅ | 弹窗与设置行均换 COUI Preference / ArrowPreference |

## 14. 验收

| 项目 | 状态 | 说明 |
| --- | --- | --- |
| 单元测试 | ✅ | 142 个测试全部通过 |
| Lint | ✅ | `:app:lintDebug` 通过 |
| Debug/Release 构建 | ✅ | `assembleDebug` / `assembleRelease` 通过 |
| 真机逐页截图检查 | ✅ | Schedule/Courses/Settings/子页面/弹窗 |
| 打包最新版本 | ✅ | `build_release/Huiniao_2.1_coui_20261209_225024.apk`（固定签名） |
| Push | ✅ | 已推送 GitHub |
