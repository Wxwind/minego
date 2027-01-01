# MineGo 与 MyGo 组件配置审查

2026-12-26 · 历史审查快照。后续已更新主题、输入、选择、分栏、图片和浮层等组件，最新配置见 [组件文档](../website/docs/components.md) 和 [主题文档](../website/docs/theme.md)。以下差异保留供对照。依据本地 MyGo 的 `ui/*.go`、`style`、`docs-zh/ui`，以及 MineGo 的 `Ui.java`、`UiView.java`、`node`、`widget`、`style`、`motion`、`render` 与网站文档。结果按配置的实际作用分类。同一组件可以同时出现于多列。① 仅指列出的常规用法对应，不保证两端的全部边界、平台细节或像素相同。除 Tooltip 外是静态审查，未运行 MyGo 对照实验。下方附源码索引，便于逐项复核。

## 建议顺序

1. **P0 输入与表单**。先规范用户编辑、粘贴、程序赋值、只读、提交和错误聚焦。单行 Enter、多行 Ctrl/Cmd+Enter、中文输入、代理对和撤销要分别测试。密码遮罩还应覆盖复制、旁白和调试输出。先处理这些会影响数据正确性的问题。
2. **P1 通用能力**。补主题默认值及覆盖顺序、分栏、图片、快捷键、等宽选择、菜单和弹窗。先确认横向滚动与虚拟化坐标约定，再给列表、树和表格复用。优先解决有参数却无效果的情况。
3. **P2 扩展能力**。按下游需求安排可变行高、多选、重排、编辑、日历、排版和动画扩展。日历是新组件，需独立设计，不能作为少量遗漏配置估算。
4. **平台适配**。保留 Minecraft 本身的渲染、键盘和旁白路径。对系统级功能单独评估，不承诺与桌面窗口一一对应。

## 配置差异

下表中 ③ 包括可在框架层实现但需要新增组件或基础设施的能力。④ 单列在后文。短横线表示该行未列出该类差异。

| 范围 | ① 已对应 | ② 有实现但行为或作用域不同 | ③ 尚缺 | 优先级 |
|---|---|---|---|---|
| Theme | background、surface、hover、pressed、text、muted、border、accent、onAccent、fontSize、spacing、tooltipDelay、tooltipWarm | LIGHT/DARK 预设不提供 Dark 字段。S.radius 仅对样式生效，Node.focusRingOffset / Color 仅对节点生效，焦点环线宽写死为 1。ScrollView.scrollbarStyle 只作用于单个滚动视图 | Radius、FocusRingWidth/Offset、Focus、Scrollbar/Width/Style、DisabledOpacity、DisableAutoDimming、AccentHover/Pressed、InactiveAccent、Danger、Warning、Success、Selection、BorderStrong、Inverse/Text、Font、WithAccent、WithPreferences、Rem、Space | P1 |
| Tooltip | 默认与自定义延迟、连续悬停、键盘、Esc、禁用、作用域、截断、贴靠、跟随和静止定位 | 当前按帧读取等待中的主题。MyGo 对同一等待目标提前返回。MineGo 的指针模式仅双轴，背景与文字固定，tooltip 文本不会自动写入 description。滚轮处理覆盖实际消费滚动的节点，未复刻全部浮层和富文本链接联动 | 单轴定位、TooltipBase、SetTooltipStyle、链接独立提示、自动旁白描述 | P1 |
| Node 与容器 | children、style/baseStyle、ref、key、visible/hidden、enabled/disabled、checked、group、onClick、onHover、onPress、onFocus、onChange、坐标转换、测量、重挂、移除、draw/drawOver、dividers | 语义状态经 Semantics/AccessState 汇总为 Minecraft 旁白。描述、错误不会自动建立跨节点关系 | DescribedBy、LabelledBy、Controls、ActiveDescendant、HasPopup、RoleDescription、AccessMixed、行列及集合位置、语言、排序及范围语义 | P1 |
| 焦点与键盘 | focus、autoFocus、focusBind、focusGroup、focusWithin、focusVisible、tabStop、keepFocus、onKey/Up、onShortcut、overlayShortcut | 方向导航基于本地组及键码，编辑器优先处理文本键。焦点环开关、颜色、偏移可设 | 窗口级 SetSpatialFocus、快捷键描述与重复策略、FocusSelectsText、独立公开 Blur | P1 |
| 指针与拖放 | hitTest、ignoreInput、passThrough、onPointer/Move、onPressInside/Outside、onScroll、scrub、dragFrom、dragLook、dragStartDistance、onDrop 等 | 支持界面内拖放，数据类型和来源受本地模型约束 | DragAxis、OnLongPress、通用数据交换、列表拖出与拖选 | P2 |
| 布局与样式 | row、column、box、spacer、divider、zStack、宽高/上下限、padding、margin、gap、align、justify、radius、border、opacity、clip、位移缩放旋转及交互态 | grid 以列数为主，Length 提供 AUTO/FILL/PX/PERCENT/FR。裁剪不等同于完整 Overflow | Tracks、Repeat、RowSpan、ColumnSpan、GapX/Y、MinContent、FitContent、独立 Grow/Shrink、换行布局、阴影、渐变、遮罩 | P1–P2 |
| Text、RichText、Link、EditableText | 动态文本、保留空格、首部/中部截断、选择、匹配高亮、内容过渡 | RichText 借用 Component，link 使用带下划线的按钮，EditableText 进入编辑后复用输入控件 | MaxLines、NoWrap 独立配置、富文本片段的链接焦点与提示、行高、字距和基线偏移 | P2 |
| TextInput | readOnly 支持静态和响应式，placeholder、onChange | EditBox 的 MaxLength 固定 Integer.MAX_VALUE。select(anchor,cursor) 能设选区，selection() 返回选中文本。onKey 不等同 OnTextKey，改 Signal 不等同 ReplaceText | MaxLength、Password、OnSubmit、OnTextKey、OnPaste、ReplaceText、TextRanges、选区位置读取、响应式占位 | P0 |
| TextArea | placeholder、onChange、换行、滚动 | MultiLineEditBox 按宽高重建。Enter 换行，固定高度不等同 Lines | Lines、ReadOnly、MaxLength、OnSubmit、OnPaste、OnTextKey、TrackLines、ReplaceText、TextSelection/SetTextSelection、TextRanges | P0 |
| SearchField、NumberInput、DecimalInput、Stepper | 搜索框自有 placeholder/onSubmit，数字范围和步长、提交及恢复 | 外层组件各自处理提交，访问 input() 可复用部分单行配置，数字草稿有独立转换逻辑 | 共用输入限制、粘贴过滤和格式化钩子 | P1 |
| Form、Field | Form.onSubmit、submit 时查找无效控件并聚焦；Node.description/error/invalid/errorMessage 可单独设置 | field 返回容器，自动给首个可聚焦控件设置标签。在容器上调用语义方法不会生成描述行、错误行或同步传给控件 | Field.Control、Description、Error、Invalid、ErrorMessage 联动及 DescribedBy | P0 |
| ShortcutRecorder | 点击录制，Esc 取消，退格或删除清除，支持通用 label 和 focus | armed 是私有 Signal，onChange 只观察值变更，focus 不会主动开始录制 | Placeholder、Validate、OnRecording、Recording、Record | P1 |
| Button、PrimaryButton、Checkbox、Radio、Switch、Toggle 及分组 | 点击、禁用、值绑定、组焦点、选中态 | 内置外观与构造参数固定，组合 Node 可定制但没有全部 Base 接口 | CheckboxStateBase 三态、ButtonBase、CheckboxBase、RadioBase、SwitchBase 等自定义内容入口 | P2 |
| Choice、Segmented、Tabs、TabPanels | 索引绑定、水平焦点组、面板切换 | Choices.bar 以标签创建子项，不提供 ChoiceElement 构建器 | FillEqually、独立 Choice 内容、可关闭标签、OnClose、Reorder | P1 |
| Select、MultiSelect | 单选值与多选集合绑定 | multiSelect 展开为一组复选项，Node.label 是通用语义名，无法控制收起时的摘要 | MultiSelect.Label、Placeholder、SelectBaseMultiple、可组合弹出项 | P1 |
| Combobox、Autocomplete、TokenField | Suggestions 提供输入、候选及键盘选择 | input() 可设输入框 placeholder，外层没有同等 TokenField 配置，查询和展开状态由内部维护 | Query、独立 token 提示、Filter、Filtering、Highlighted、Inline、Empty、SetOpen 等部件接口 | P2 |
| Slider、StepSlider、RangeSlider、Rating | 最小值、最大值、步长、双滑块、星级数量 | 水平轨道及星形内容由组件绘制 | SliderBase 和可组合轨道、拇指绘制 | P2 |
| ColorPicker、ColorWell、Meter、ProgressBar、Spinner | 颜色信号、数值范围、进度、阈值和忙碌指示 | 色值和绘制采用 MC 的整数颜色与绘制接口 | 自定义绘制部件、主题语义色复用 | P2 |
| Split | 水平/垂直、像素/比例、拖动、键盘调整 | minima(a,b) 仅约束两个最小值，Limits 还含最大值。分隔条固定 5 | Reset、Second、Collapsed、Gap、Handle、完整 Limits、LimitsFunc | P1 |
| Image、Avatar | 动态纹理、固有尺寸、头像纹理与首字母 | Image.paintSelf 直接绘制到 bounds，调整节点宽高不提供图像裁切策略 | Fit、ObjectPosition、Grayscale | P1 |
| Icon、SVG、Canvas | 字形、纹理、SVG 加载/解析、着色、内容过渡、绘制回调 | SVG 通过 JSVG 栅格化后上传纹理，Canvas 使用 PaintContext | SVG.WithDark、Size、Unsupported、与 MyGo Image 对接的图像对象（已有 rasterize 输出 BufferedImage）、可配置路径与复杂画刷 | P2 |
| ScrollView、ScrollState | scrollTo、scrollSnap、keepScrollbars、scrollbarInsets、followEnd、trackScroll、scrollIntoView、reveal | scrollbarAxes(horizontal,vertical) 只读取 vertical。scrollbarStyle 支持宽度、最小长度和颜色。状态仅 y/maxY，target 也是纵向 | X/MaxX、双轴滚动、主题滚动条、独立轨道与滑块、AlwaysBounce、PullToRefresh | P1 |
| List、GridView | 固定 rowHeight、cellSize、键控挂载、select、scrollToIndex | VirtualList 固定额外挂载一行，单选；索引定位不同于按键或偏移保持 | Overscan、EstimatedRowHeight、SelectMany、OnActivate、Reorder、DragSelect、Header、EndReached、NearEnd、KeepOffset、RowStyle、ItemLabel、MenuKeepsSelection | P1–P2 |
| Tree | 展开集合、层级、单选、固定行高 | DataViews.tree 将树扁平化为虚拟列表，缩进和箭头内置 | Indent、Prefix、RowLabel、RowStyle、EstimatedRowHeight、Overscan、SelectMany、OnActivate、Toggles、DragSelect、MoveAnimation | P2 |
| Table、OutlineTable | 列标题/宽度/绘制、比较器、sortBy、行选择、层级展开 | 部分属性经 body() 配置，仅行虚拟化、单选；排序调用不等同外部 Sort 状态 | VirtualColumns、列与单元格选择、多选、HeaderCell、HeaderMenu、CellMenu、TypeToEdit、重排、拖选、行列样式、KeepOffset、Prefix | P2 |
| Toolbar、Breadcrumbs、Sidebar、Badge、Collapsible、Accordion | 框架提供组合入口，侧栏项及折叠状态绑定 | 组合容器与通用节点负责布局，非完整的可定制部件 API | ToolbarOverflow、SplitButton、AccordionBase、独立 Item/Panel 部件 | P2 |
| ContextMenu、PopoverMenu、MenuButton | item、separator、disabled、keepOpen、动作、焦点与退出 | Menu.Item 保存文本和动作，按打开时状态重建，非完整 MenuItem | Submenu、EditItems、MaxWidth、ItemStyle、SeparatorStyle、ID、Icon/Color、Checked、Radio、Danger、Shortcut、Subtitle、Tooltip、Trailing、Content、OnHighlight | P1 |
| Overlay、Dialog、AlertDialog、Popover | 模态、Esc、焦点恢复、局部主题、锚点布局 | Layers.popup 按有无 anchor 分支，面板边框、圆角、留白及遮罩内置。Popover 默认下方，空间不足翻至上方 | AttachedPlacement、DialogFor、DialogBase、可配置关闭策略 | P1 |
| Toast | show、dismiss、时长、单个动作 | 由 ToastViewport 实例持有消息，非 Context 集中调度 | ToastViewportBase、ActionButton、CloseButton 自定义部件 | P2 |
| 动画与过渡 | 浮点动画、弹簧、缓动、关键帧、帧回调、enter/exit、childExit、match、内容过渡、减少动效 | AnimatedFloat 主动值以浮点为主。Timeline 支持绝对起点、播放/暂停/反转/重启及 seekProgress，durationNanos 返回纳秒 | Timeline.Label、Seek、Time、Progress、Settled、相对标签定位、独立 AnimatedColor API、更多样式轨道 | P2 |
| Calendar、RangeCalendar | — | 在 MineGo 的 Ui 和 widget 中均未找到日历组件 | 单日 Calendar.Browse/OnChoose、范围 RangeCalendar.Months/OnChoose。Months 属于范围日历，支持 1–3 个月 | P2 |

## ④ 受平台限制，不建议原样移植

| MyGo 能力 | 原因及可保留的能力 |
|---|---|
| InputMethod、Autofill、Autocorrect、Capitalize、Keyboard、ReturnKey、Composing、KeyboardDismiss | 当前 EditBox、MultiLineEditBox 与 GLFW 输入链路没有同等的系统输入法、移动端键盘和自动填充控制。长度、密码遮罩、粘贴回调仍属框架可做项 |
| OnTouch、OnPinch、触摸压力、系统级文件拖放、跨应用拖放、系统菜单 | 普通 Minecraft Screen 不提供同等事件和系统集成，界面内拖放、长按和键盘操作仍可实现 |
| 原生无障碍树、系统读屏关系发布 | 当前采用 Minecraft 旁白。可先在框架内补语义关联和朗读文本，不依赖原生控件树 |
| DragWindow、MaximizeButton、OnWindowDoubleClick、NativeGlass、系统材质及窗口偏好 | Minecraft 管理游戏窗口，普通 Mod 界面不独占系统标题栏及合成器。界面内遮罩、渐变和自绘效果仍可实现 |

## 复核索引

下表列出本地 MyGo 对应类型公开方法及 MineGo 核查入口，按名字去重。包含构造参数、继承或组合能实现的功能，不能按同名方法数量判断缺失数。未把平台窗口、路由器、视频等整套未迁移模块当作现有组件配置。源文件均相对各自项目，Java 包根为 `src/main/java/top/wxwind/minego`。

| MyGo 类型 | MyGo 源文件 | MineGo 核查入口 | MyGo 公开方法 |
|---|---|---|---|
| Theme | color.go, theme.go | [Theme](../src/main/java/top/wxwind/minego/style/Theme.java)、[Node](../src/main/java/top/wxwind/minego/node/Node.java)、[ScrollView](../src/main/java/top/wxwind/minego/widget/ScrollView.java) | Rem、Resolve、Space、WithAccent、WithPreferences |
| Element | access.go, access_props.go, access_text.go, accessprops.go, bases_popup.go, content.go, custom.go, direction.go, dragdrop.go, draggable.go, drop.go, effect.go, elsize.go, engine.go, focus.go, focusring.go, form.go, groups.go, hooks.go, inputmore.go, inview.go, layer.go, mask.go, material.go, menu.go, nativeglass.go, onchange.go, pinch.go, reparent.go, richtext.go, rules.go, scrollbar.go, scrollstate.go, scrollto.go, scrub.go, snap.go, styleattrs.go, table.go, textclient.go, texthighlight.go, textselect.go, titlebar.go, tooltip.go, touch.go, touches.go, transition.go, transitioning.go, truncate.go, truncated.go | [Node](../src/main/java/top/wxwind/minego/node/Node.java)、[Container](../src/main/java/top/wxwind/minego/node/Container.java)、[UiView](../src/main/java/top/wxwind/minego/UiView.java)、[ScrollView](../src/main/java/top/wxwind/minego/widget/ScrollView.java)、[Text](../src/main/java/top/wxwind/minego/widget/Text.java)、[Tooltip](../src/main/java/top/wxwind/minego/node/Tooltip.java) | AccessChildren、AccessDisabled、AccessHidden、AccessMixed、AccessSelected、AccessText、ActiveDescendant、AlwaysBounce、AttachedPlacement、AutoFocus、BaseStyle、Baseline、Blur、Bounds、Busy、Cache、Checked、ChildExit、Children、ColumnCount、ColumnIndex、ContentTransition、ContextMenu、Controls、CopyData、Current、Debug、DescribedBy、Description、DimDisabled、Direction、Disabled、Dividers、Drag、DragAxis、DragData、DragDataFrom、DragFrom、DragLook、DragStartDistance、DragWindow、Draggable、Draw、DrawOver、Effect、Error、ErrorMessage、Expanded、Focus、FocusBind、FocusGroup、FocusRing、FocusRingColor、FocusRingOffset、FocusVisible、FocusWithin、Focusable、Focused、FollowEnd、Group、HasPopup、Hidden、HighlightText、HitTest、ID、IgnoreInput、InView、Invalid、KeepFocus、KeepOpen、KeepScrollbars、Key、KeyShortcuts、KeyboardDismiss、Label、LabelledBy、Lang、LayoutBounds、Level、LocalToWindow、Mask、Material、MaterialFunc、MaximizeButton、Measure、MeasureWithin、Menu、MenuBase、Modal、Multiline、Multiselectable、NativeGlass、ObserveInput、OnChange、OnClick、OnDataDragOver、OnDataDrop、OnDragMissed、OnDragMove、OnDragOver、OnDragging、OnDrop、OnDropOperation、OnFileDragMove、OnFileDragOver、OnFileDrop、OnFocus、OnFocusLeave、OnHover、OnKey、OnKeyUp、OnLongPress、OnMenuPress、OnPinch、OnPointer、OnPointerMove、OnPress、OnPressInside、OnPressOutside、OnScroll、OnShortcut、OnTouch、OnWindowDoubleClick、Orientation、OverlayShortcut、PassThrough、Place、Placeholder、Placer、PopoverMenu、PopoverMenuButton、PositionInSet、PreserveSpaces、PullToRefresh、Range、ReadOnly、Ref、Relayout、Remove、Repaint、ReparentBefore、ReparentTo、Reveal、Role、RoleDescription、RowCount、RowIndex、ScrollIntoView、ScrollSnap、ScrollTo、ScrollbarAxes、ScrollbarInsets、ScrollbarStyle、Scrollbars、Scrub、Selectable、Selected、SelectedTexts、Selecting、SetChanged、Shown、Size、Sort、Step、Style、TabStop、TextClient、TextInputClient、Tooltip、TooltipAtPointer、TooltipFollowsPointer、TooltipPlacement、TooltipTruncated、TrackScroll、Transitioning、TruncateMiddle、TruncateStart、Truncated、Unselectable、Valid、Value、WindowToLocal |
| FieldElement | form.go | [Form](../src/main/java/top/wxwind/minego/widget/Form.java)、[Node](../src/main/java/top/wxwind/minego/node/Node.java) | Control、DescribedBy、Description、Error、ErrorMessage、Invalid、Style |
| TextAreaElement | keyboard.go, onchange.go, textarea.go, textlimit.go, textlines.go, textranges.go | [TextArea](../src/main/java/top/wxwind/minego/widget/TextArea.java) | Autocorrect、Autofill、Capitalize、Composing、InputMethod、Keyboard、Lines、MaxLength、OnChange、OnPaste、OnSubmit、OnTextKey、Placeholder、ReadOnly、ReplaceText、ReturnKey、SetTextSelection、TextRanges、TextSelection、TrackLines |
| TextLines | textlines.go | [TextArea](../src/main/java/top/wxwind/minego/widget/TextArea.java) | AppendRows、At、Count、Height、Rows、Top |
| TextInputElement | keyboard.go, onchange.go, textinput.go, textlimit.go, textranges.go | [TextInput](../src/main/java/top/wxwind/minego/widget/TextInput.java)、[SearchField](../src/main/java/top/wxwind/minego/widget/SearchField.java) | AutoComplete、Autocorrect、Autofill、Capitalize、Composing、InputMethod、Keyboard、MaxLength、OnChange、OnPaste、OnSubmit、OnTextKey、Password、Placeholder、ReadOnly、ReplaceText、ReturnKey、Search、SetTextSelection、TextRanges、TextSelection |
| TextKey | textedit_input.go | [TextInput](../src/main/java/top/wxwind/minego/widget/TextInput.java)、[SearchField](../src/main/java/top/wxwind/minego/widget/SearchField.java) | SetText、Text |
| ChoiceElement | tabs.go | [Choices](../src/main/java/top/wxwind/minego/widget/Choices.java)、[Ui](../src/main/java/top/wxwind/minego/Ui.java) | Choice、FillEqually |
| TabsParts | tabs.go, tabs_move.go | [Choices](../src/main/java/top/wxwind/minego/widget/Choices.java)、[Ui](../src/main/java/top/wxwind/minego/Ui.java) | CloseButton、OnClose、Reorder、Tab |
| SelectParts | bases_popup.go | [Ui](../src/main/java/top/wxwind/minego/Ui.java)、[Choices](../src/main/java/top/wxwind/minego/widget/Choices.java) | Close、Item、Open、Popup |
| MultiSelectElement | select.go | [Ui](../src/main/java/top/wxwind/minego/Ui.java)、[Choices](../src/main/java/top/wxwind/minego/widget/Choices.java) | Label、Placeholder |
| ComboboxParts | combobox.go | [Suggestions](../src/main/java/top/wxwind/minego/widget/Suggestions.java) | Close、Empty、Filter、Filtering、Highlighted、Inline、Item、Open、Popup、SetOpen、Suggest |
| TokenFieldElement | search.go | [Suggestions](../src/main/java/top/wxwind/minego/widget/Suggestions.java) | AutoFocus、Focus、Label、Placeholder、Query、Tooltip |
| ShortcutRecorderElement | shortcutrecorder.go | [ShortcutRecorder](../src/main/java/top/wxwind/minego/widget/ShortcutRecorder.java) | Focus、Label、OnRecording、Placeholder、Record、Recording、Validate |
| SplitElement | split.go | [Split](../src/main/java/top/wxwind/minego/widget/Split.java) | Collapsed、Gap、Handle、Limits、LimitsFunc、Reset、Second |
| CalendarElement | date.go | [Ui](../src/main/java/top/wxwind/minego/Ui.java) | Browse、OnChoose、Style |
| RangeCalendarElement | daterange.go | [Ui](../src/main/java/top/wxwind/minego/Ui.java) | Months、OnChoose、Style |
| ImageElement | image.go | [Image](../src/main/java/top/wxwind/minego/widget/Image.java) | Fit、Grayscale、ObjectPosition |
| SVG | image.go | [Svg](../src/main/java/top/wxwind/minego/render/Svg.java)、[Icon](../src/main/java/top/wxwind/minego/widget/Icon.java) | Image、Size、Unsupported、WithDark |
| ScrollState | scrollstate.go | [ScrollState](../src/main/java/top/wxwind/minego/widget/ScrollState.java)、[ScrollView](../src/main/java/top/wxwind/minego/widget/ScrollView.java) | MaxX、MaxY、ScrollTo、Scrolling、Target、X、Y |
| Scrollbar | scrollbar.go | [ScrollState](../src/main/java/top/wxwind/minego/widget/ScrollState.java)、[ScrollView](../src/main/java/top/wxwind/minego/widget/ScrollView.java) | OffsetAt、Scrolls、Thumb |
| ListElement | dragselect.go, list.go, list_dragout.go, list_reorder.go, list_side.go | [VirtualList](../src/main/java/top/wxwind/minego/widget/VirtualList.java) | AtEnd、ContentHeight、DragLabel、DragRows、DragSelect、DragSelecting、EditChosen、EndReached、EstimatedRowHeight、ExtendTo、FollowAnimation、FollowEnd、Header、HoldPlace、HoldRow、Keep、KeepAccent、KeepFocus、KeepOffset、Label、MadeWhileShown、MenuKeepsSelection、MoveAnimation、NearEnd、OnActivate、OnWidth、Overscan、Reorder、Reveal、Role、RowHeight、RowLabel、RowStyle、RowWidth、ScrollBy、ScrollTo、ScrollToEnd、ScrollWith、ScrollX、Select、SelectMany、SelectionColor、SelectionTextColor、Style、ToggleAt、Toggles、Visible |
| ListRow | list.go | [VirtualList](../src/main/java/top/wxwind/minego/widget/VirtualList.java) | Element、Focused、Index、Selected |
| GridElement | gridview.go, gridview_reorder.go | [VirtualList](../src/main/java/top/wxwind/minego/widget/VirtualList.java) | CellSize、ItemLabel、Label、MenuKeepsSelection、OnActivate、Reorder、ScrollTo、Select、SelectMany、Style |
| TableElement | cellselect.go, table.go, table_typeedit.go | [DataViews](../src/main/java/top/wxwind/minego/widget/DataViews.java)、[VirtualList](../src/main/java/top/wxwind/minego/widget/VirtualList.java) | CellMenu、CellSelect、CellSelected、CellsStyle、Columns、DragLabel、DragRows、DragSelect、EditChosen、Header、HeaderCell、HeaderMenu、KeepOffset、KeepScrollbars、Label、MenuKeepsSelection、OnActivate、Reorder、RoundRows、RowHeight、RowLabel、ScrollbarAxes、ScrollbarInsets、ScrollbarStyle、Scrollbars、Select、SelectColumns、SelectMany、SelectedColumns、Sort、SortBy、Style、ToggleAt、Toggles、TypeToEdit、VirtualColumns |
| TreeElement | tree.go | [DataViews](../src/main/java/top/wxwind/minego/widget/DataViews.java)、[VirtualList](../src/main/java/top/wxwind/minego/widget/VirtualList.java) | DragSelect、EstimatedRowHeight、Expanded、Indent、Label、MenuKeepsSelection、MoveAnimation、OnActivate、Overscan、Prefix、RowHeight、RowLabel、RowStyle、Select、SelectMany、Style、ToggleAt、Toggles |
| TreeRow | tree.go | [DataViews](../src/main/java/top/wxwind/minego/widget/DataViews.java)、[VirtualList](../src/main/java/top/wxwind/minego/widget/VirtualList.java) | Arrow、Depth、Expanded、HasChildren、Toggle |
| OutlineTableElement | outline.go | [DataViews](../src/main/java/top/wxwind/minego/widget/DataViews.java)、[VirtualList](../src/main/java/top/wxwind/minego/widget/VirtualList.java) | CellSelect、Expanded、Indent、KeepOffset、Label、OnActivate、Prefix、RowHeight、RowLabel、Select、SelectMany、Sort、Style |
| Menu | menu.go, menu_edit.go | [Menu](../src/main/java/top/wxwind/minego/node/Menu.java)、[UiView](../src/main/java/top/wxwind/minego/UiView.java) | EditItems、Item、ItemStyle、MaxWidth、Separator、SeparatorStyle、Style、Submenu |
| MenuItem | menu.go | [Menu](../src/main/java/top/wxwind/minego/node/Menu.java)、[UiView](../src/main/java/top/wxwind/minego/UiView.java) | Checked、Content、Danger、Disabled、ID、Icon、IconColor、OnClick、OnHighlight、Radio、Shortcut、Subtitle、Tooltip、Trailing |
| MenuParts | bases_popup.go | [Menu](../src/main/java/top/wxwind/minego/node/Menu.java)、[UiView](../src/main/java/top/wxwind/minego/UiView.java) | CheckItem、Close、Group、Item、Popup、RadioItem、Separator、Submenu |
| ToastParts | toast.go | [ToastViewport](../src/main/java/top/wxwind/minego/widget/ToastViewport.java) | ActionButton、CloseButton、Dismiss |
| Animated | animated.go | [AnimatedFloat](../src/main/java/top/wxwind/minego/motion/AnimatedFloat.java)、[ColorTrack](../src/main/java/top/wxwind/minego/motion/ColorTrack.java) | Animate、Any、Format、Get、Jump、Peek、Play、Set、Settled、Stop、Target、Velocity |
| AnimatedColor | animatedcolor.go | [AnimatedFloat](../src/main/java/top/wxwind/minego/motion/AnimatedFloat.java)、[ColorTrack](../src/main/java/top/wxwind/minego/motion/ColorTrack.java) | Animate、Get、Jump、Peek、Set、Settled、Stop、Target |
| Timeline | timeline.go | [Timeline](../src/main/java/top/wxwind/minego/motion/Timeline.java) | Duration、Label、Pause、Play、Playing、Progress、Restart、Reverse、Seek、SeekProgress、Settled、Time、Tween |
| FrameLoop | frameclock.go | [FrameLoop](../src/main/java/top/wxwind/minego/motion/FrameLoop.java) | Running、Start、Stop |
