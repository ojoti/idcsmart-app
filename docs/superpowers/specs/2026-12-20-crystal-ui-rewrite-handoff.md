# 安卓 App UI 重写交接文档 · 晶体玻璃（Crystal Glass）

> 交接对象：接手实现 UI 重写的开发者或 AI。
> 本文只写已对齐的决策、约束与验收标准；未写死的细节由实现者决定，但不得违反「硬约束」。

## 1. 任务目标

把 IDCSMART V10 客户中心安卓客户端（`com.mianyupro.client`，Kotlin + Jetpack Compose）当成一个新软件，**一次性重写全部 UI 层**。贯穿全局的材质是「液态玻璃」——要求面板：

- **会呼吸**（周期微缩放 + 亮度起伏）
- **随视角流动**（折射与高光随视角向量变化）
- **像活晶体切割而成的半透明面板**（多面晶面切面 + 交界亮线 + 斜切高光）

**只重写 UI 层**：数据层（`core/{account,auth,commerce,config,content,host,network,plugin,ticket}` 的 Api / Models / Repository）、ViewModel、业务逻辑全部不动。ViewModel 对外状态与调用方式不变，`core/web` 的 WebView 桥接逻辑不变。

## 2. 已定决策（用户逐项确认，不可回退）

| # | 议题 | 决策 |
|---|---|---|
| 1 | 范围与节奏 | 全量一次性重写 UI；数据层与 ViewModel 不动 |
| 2 | 玻璃基调 | 混合：**纯白底 + 极淡冷色光带** 作背景；**磨砂面板**（模糊更大、对比更稳） |
| 3 | 晶体切面 | **多面晶面**：面板表面分 3 个大晶面，明暗与折射略有差异，交界处有亮线；文字排版避开交界线 |
| 4 | 信息架构 | **连导航一起重排**：以「我的服务」为核心，首页 = 服务总览 + 待办；产品 / 订单 / 工单 / 账户收进二级入口；深链与用户习惯需重新适配 |
| 5 | 视角来源 | **不用传感器**：滚动 + 拖拽 + 自动漂移 |
| 6 | 引擎方案 | **方案 A**：新建 `core/ui/crystal` 引擎（AGSL `RuntimeShader` 真折射，旧 `core/ui/glass` 整体删除），不在旧 glass 上打补丁、不引第三方 backdrop 库 |

## 3. 硬约束

- 不新增第三方依赖（现有：Compose BOM 2024.12.01、navigation-compose 2.8.5、Hilt 2.52、Retrofit、kotlinx-serialization、Coil 等）。
- 不修改服务端与接口；不改数据层 / ViewModel 的公开契约。
- 不改 `minSdk 26` / `targetSdk 35` / `compileSdk 35` / Kotlin 2.0.21 / AGP 8.7.3。
- 不用传感器（加速度计 / 陀螺仪均不接）。
- 界面文案沿用中文硬编码（仓库约定，`strings.xml` 仅 `app_name`）。
- 不提交 `keystore/`、`keystore.properties`、`local.properties`、真实域名凭据或 token；日志不输出敏感信息。
- 提交前 `./gradlew :app:testDebugUnitTest :app:assembleDebug` 必须通过（Windows 下用 Git Bash）。CI 走官方仓库：`-PuseAliyunMirrors=false`（`CI=true` 时自动切换）。
- 默认不写注释；仅在「为什么」不明显时写一行。

## 4. 视觉规范（设计令牌）

以下数值来自已过审的浏览器原型，实现时以此为准。

### 4.1 背景光场

- 底色 `#FFFFFF`
- 3 个冷色径向光斑叠加：

| 光斑 | 颜色 | 椭圆范围 | 位置 |
|---|---|---|---|
| 1 | `rgba(120,170,255,.16)` | 40% × 30% | 22% 28% |
| 2 | `rgba(150,225,255,.14)` | 36% × 26% | 78% 66% |
| 3 | `rgba(190,170,255,.10)` | 30% × 22% | 55% 12% |

- 自主漂移：14s `ease-in-out` 往返，`translate(-4%,-2%) rotate(-3deg) scale(1)` ↔ `translate(5%,3%) rotate(4deg) scale(1.08)`
- 三层随视角向量做视差，系数建议 `1.0 / 0.6 / 0.35`

### 4.2 面板（磨砂 + 晶面 + 高光）

| 属性 | 值 |
|---|---|
| 填充 | `rgba(255,255,255,.46)` + 背景模糊 `22dp`、饱和度 `130%` |
| 圆角 | `16dp` |
| 投影 | `0 10 28 rgba(30,50,100,.16)` |
| 内顶高光 | `inset 0 1 0 rgba(255,255,255,.75)` |
| 主文字色 | `#1B2740`（浅色层级可用 `#16233F`） |
| 主间距 | `12dp` |

**晶面层**（三块多边形，坐标按面板宽高的百分比，参照 100×100 viewBox）：

| 面 | 多边形 | 渐变 |
|---|---|---|
| 1 | `(0,0) (62,0) (34,100) (0,100)` | 120°，`rgba(255,255,255,.6)` → 透明（60%） |
| 2 | `(62,0) (100,0) (100,58) (34,100)` | 200°，`rgba(165,200,255,.38)` → 透明（62%） |
| 3 | `(100,58) (100,100) (34,100)` | 60°，`rgba(255,255,255,.4)` → 透明（70%） |

**交界亮线**：`(62,0)→(34,100)` 白 95%，`(100,58)→(34,100)` 白 75%，线宽约 0.7（按 100 单位比例换算到 dp）。每面明暗差约 ±6%。

**文字避让规则**：主文字栏占面板左侧 ≤60% 宽，不跨过 `(62%,0)→(34%,100%)` 斜线；右侧留给辅助数值 / 装饰 / 图标。

### 4.3 动效

| 动效 | 参数 |
|---|---|
| 呼吸 | 5.2s `ease-in-out` 循环：`scale 1 → 1.014`，`brightness 1 → 1.05`；面板间相位错开 0–1.2s |
| 扫光 | 高光带宽 60%、高 220%、倾角 18°，`linear-gradient(90deg, transparent, rgba(255,255,255,.5), transparent)`，6.4s `cubic-bezier(.4,0,.2,1)` 从 `left:-80%` 扫到 `130%`（55% 处到达，之后停在屏外） |
| 漂移 | 14s（见 4.1） |
| 拖拽回弹 | 松手后 600ms 缓动回到中位 |

### 4.4 排版与形状参考（原型尺度）

- 面板标题：12sp、字距 0.04em、不透明度 0.72；大数字：22sp、字重 600
- 列表占位条：高 12、圆角 6、不透明度 0.16、间距 8
- 底部胶囊导航：高约 40–42、圆角全圆；指示点为 18 的圆点（选中不透明度 0.9，未选 0.28）

## 5. 材质引擎 `core/ui/crystal`

建议文件布局（可按职责微调，但边界要守住：**页面只依赖组件库，不直接碰着色器**）：

```
core/ui/crystal/
  CrystalTier.kt          // enum CrystalTier { FULL, STANDARD, LITE } + CrystalMode + resolveCrystalTier() + LocalCrystalTier
  CrystalMotion.kt        // 动效常量：呼吸周期/幅度、扫光、漂移、回弹
  ViewVector.kt           // 视角向量数据类 + 纯函数（可单测）
  CrystalScope.kt         // CompositionLocal：tier / ViewVector / 动效开关
  CrystalField.kt         // 全屏程序化背景光场（Canvas，无快照）
  CrystalPanel.kt         // 面板：磨砂 + 晶面 + 亮线 + 边缘高光 + 呼吸 + 扫光
  CrystalShader.kt        // AGSL 着色器源码 + RuntimeShader 封装（API 33+）
  CrystalBar.kt           // 顶栏 / 底栏 / 胶囊导航
  CrystalControls.kt      // 按钮 / 输入框 / Chip / 开关
  CrystalSheet.kt         // 底部抽屉 / 对话框
  CrystalState.kt         // 空 / 加载 / 错误 / 骨架
  DevicePerformance.kt    // 自 glass 包迁移
  FrameMonitor.kt         // 自 glass 包迁移
  CrystalSettingsStore.kt // 自 GlassSettingsStore 迁移
```

### 5.1 背景光场 `CrystalField`

- 画在全屏 Canvas 上（`drawBehind` / `withFrameNanos` 驱动），**不再截内容快照**——面板下面必须是可被折射的实时背景。
- 由「白色底 + 3 个冷色光斑 + 漂移 + 视差」组成。

### 5.2 视角向量 `ViewVector`

```
v = clamp(滚动偏移 × k1 + 拖拽位移 × k2 + 自动漂移(t))
```

- **滚动**：当前列表 / 页面的滚动量归一化（如 `LazyListState` 的 `firstVisibleItemIndex` 与 `firstVisibleItemScrollOffset` 合成）
- **拖拽**：指针相对屏幕中心的归一化偏移，松手后 600ms 缓动回弹
- **自动漂移**：两个不同周期的低频正弦叠加，保证静止时也在流动
- 由 `CrystalScope` 统一提供，组件只读；计算部分写成纯函数并配单测

### 5.3 档位与降级

| 档位 | 适用 | 效果 |
|---|---|---|
| FULL | API 33+ | AGSL 真折射（晶面采样偏移 + 每面明暗）+ 晶面 + 呼吸 + 流动 |
| STANDARD | API 31–32，或 FULL 掉帧 | 无折射，晶面用渐变 + 亮线近似，呼吸与流动保留 |
| LITE | 更低端或手动选择 | Material3 卡片 + 极淡描边，无动效 |

- 沿用现有 `resolveGlassQuality` 的解析逻辑（改名 `resolveCrystalTier`），`GlassMode` → `CrystalMode`（AUTO/FULL/STANDARD/LITE），偏好用 DataStore 持久化。
- `FrameMonitor`（24ms 看门狗）自动降档逻辑保留；`App.onStop` 时暂停动效。
- `DevicePerformance` 自动分档保留。

### 5.4 删除

- `core/ui/glass/` 整体删除（`GlassBackdrop` / `GlassSurface` / `GlassTabBar` / `GlassQuality` / `GlassSettingsStore` / `FrameMonitor` / `DevicePerformance`），对应符号见该目录下 7 个文件。
- `GlassQualityTest` 迁移为 `CrystalTierTest`；`AppearanceScreen` 里引用 glass 设置的部分改为 crystal 设置。

## 6. 组件库

在 `core/ui/crystal` 内提供（命名可按习惯调整，语义不变）：

- `CrystalPanel`：替代现有 `Card`；带晶面、呼吸、扫光；支持 `onClick`
- `CrystalBar` / `CrystalTabBar`：顶栏、玻璃底栏；**保留现有液态切换效果**（透镜弹性滑动 + 放大回落 + 折射涟漪），档位规则：FULL 全开、STANDARD 仅滑动、LITE 静态
- `CrystalButton` / `CrystalChip` / `CrystalField`（输入框）/ 开关
- `CrystalSheet`、`CrystalDialog`
- `CrystalState`：空态、加载、错误、骨架占位
- `CrystalScaffold`（或 `CrystalRoot`）：承载 `CrystalField` + 内容 + 顶/底栏

所有现有页面中 `import com.mianyupro.client.core.ui.glass.*` 的用法要全部迁移；删除旧包后全量编译会暴露遗漏。

## 7. 导航与信息架构

现状：5 个底部 Tab = 首页 / 产品 / 订单 / 工单 / 我的（`core/ui/AppShell.kt`、`core/ui/Routes.kt`、`core/ui/AppNav.kt`）。

方向已定（**以「我的服务」为核心重排**），推荐落地结构：

| 新 Tab | 内容 | 从现状并入 |
|---|---|---|
| 服务 | 我的服务总览（主机 / 云服务器卡片 + 状态筛选 + 快捷操作 开机/关机/重装/VNC）；顶部账户余额与待办条（待付款订单、待回复工单、即将到期）；全局搜索入口 | 首页 + 产品 |
| 订购 | 产品目录、商品详情、配置下单、购物车 | 产品/目录/购物车 |
| 账单 | 订单列表与详情、支付、充值、余额明细、交易记录 | 订单 + 账户里的余额/充值/交易 |
| 支持 | 工单（列表/详情/新建）、公告、新闻、帮助、文件下载 | 工单 + 内容 |
| 账户 | 资料、安全、实名、子账户、API 密钥、SSH 密钥、流量包、卡密、提现、外观（玻璃档位）设置 | 我的 |

- 以上是推荐方案；实现者可在不偏离「服务为核心 + 其余收进二级」的前提下微调。
- **深链必须重新映射**：`core/ui/DeepLink.kt` 与 `core/ui/DeepLinkTest.kt` 要同步更新并保持绿色，原有深链路径必须继续可用。
- WebView 使用点（登录/支付回跳/VNC 等）与 `core/web` 桥接保持一致，不改回跳协议。

## 8. 现状盘点与实施建议

UI 层规模：`feature/` 8 个目录（account / auth / commerce / content / flowpacket / home / host / ticket）+ 壳层，共 153 个 `.kt`；UI 与 feature 代码约 1.7 万行（不含 ViewModel）。文件较大、改动集中处：

- `feature/host/HostAdvancedScreen.kt`（最大，高级管理）、`HostDetailScreen.kt`、`HostManageScreen.kt`、`HostsScreen.kt`、`UpgradeScreen.kt`、`RefundScreen.kt`
- `feature/commerce/`：`CatalogScreen`、`ConfigScreen`、`CartScreen`、`OrdersScreen`、`OrderDetailScreen`、`PayScreen`、`ProductDetailScreen`、`CommerceTabs`
- `feature/account/`：`AccountScreen` / `AccountTab` / `AccountWidgets`、`BalanceScreen`、`RechargeScreen`、`CardRechargeScreen`、`TransactionsScreen`、`CertificationScreen` / `CertificationFormScreen`、`SubAccounts*`、`ApiKeysScreen`、`SshKeysScreen`、`SecurityScreen`、`ProfileEditScreen`、`PasswordChangeScreen`、`PhoneChangeScreen`、`EmailChangeScreen`、`OperatePasswordScreen`、`WithdrawScreen`、`LogsScreen`、`CreditRecordsScreen`、`TrafficWarningScreen`、`ConsultScreen`、`FeedbackScreen`、`AppearanceScreen` 等
- `feature/auth/LoginScreen.kt`、`AuthFormsScreen.kt`
- `feature/ticket/`、`feature/content/`、`feature/flowpacket/`、`feature/home/`
- 壳层：`core/ui/AppShell.kt`、`AppNav.kt`、`AppLockScreen.kt`、`Routes.kt`、`DeepLink.kt`、`core/ui/theme/Theme.kt`

建议实施顺序（每步可独立编译通过并提交）：

1. **B0 引擎**：`core/ui/crystal` 材质引擎 + 组件库 + 单测；先在 `AppearanceScreen` 或一个样例页验证三档观感。
2. **B1 壳层**：`CrystalField` + 新底栏/顶栏 + 新导航与深链映射。
3. **B2 核心**：服务总览（首页）、主机列表与详情。
4. **B3 订购**：目录、详情、配置、购物车、支付。
5. **B4 账单**：订单、余额、充值、交易。
6. **B5 支持**：工单、公告/新闻/帮助/下载。
7. **B6 账户与其他**：账户全部子页、登录、锁屏、外观设置。
8. **B7 清扫**：删除 `core/ui/glass` 残留引用，全量回归与截图对比。

## 9. 测试与验收

**构建**

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug
```

**必须通过**

- 现有 8 个未受影响的 JVM 单测保持绿（`AesPasswordCipherTest`、`AppConfigTest`、`ApiClientTest`、`DeepLinkTest`、`GatewayIconResolverTest`、`WebCookieBridgeTest`、`CardRechargeParsingTest`、`FlowPacketParsingTest`）+ 迁移后的 `CrystalTierTest`
- 新增单测：`resolveCrystalTier`（模式 × 设备档 × 降档步数）、`ViewVector` 计算（滚动/拖拽/漂移/回弹/夹取）、深链新旧映射
- 功能回归：登录与自动登录、App 锁（生物识别/手势）、服务列表与快捷操作、下单-支付-回跳、充值、工单新建与回复、文件上传/下载、图片与富文本、全局搜索
- 视觉验收：至少在模拟器或真机上截三档（FULL / STANDARD / LITE）对比图；FULL 需在 API 33+ 上验证真折射；确认面板呼吸、扫光、拖拽回弹、滚动视差都在动
- 性能：滚动列表中无持续掉帧；`FrameMonitor` 触发自动降档后观感正常；LITE 下无动效

## 10. 仓库状态与环境

- 仓库：`F:\my\idc.mian\idcsmart-app`，分支 `master`，远端 `origin`（GitHub，CI 已绿）。
- 本轮 brainstorming 的浏览器原型在本地 `.superpowers/`（已 gitignore，不提交）；其数值已内联到本文第 4 节。
- 本地构建需 `local.properties` 的 `sdk.dir`（不要提交）；Windows 下注意转义。
- 无全局 git 配置：提交请用 `git -c user.name=... -c user.email=... commit`。
- 提交信息沿用仓库风格：`feat:` / `fix:` / `docs:` + 中文摘要。

## 11. 开放项（由实现者定，需在 PR 描述里说明）

- 新 IA 的最终 tab 命名与图标（推荐方案见第 7 节）
- 组件库的具体 API 形态与命名
- 晶面折射着色器的具体采样实现与强度参数（观感以第 4 节为准）
- 各批次提交粒度与 PR 拆分
