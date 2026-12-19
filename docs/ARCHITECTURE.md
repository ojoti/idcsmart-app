# 架构说明

本文面向二次开发者，说明这个 App 的分层、数据流和关键设计决策。所有路径相对
`app/src/main/java/com/mianyupro/client/`。

## 总览

- 单 Activity（`MainActivity`，`@AndroidEntryPoint`）+ 单 Activity 内的 Jetpack Compose 导航（navigation-compose）。
- 依赖注入统一走 Hilt（全仓使用 `@Inject` 构造函数注入 + `@Singleton`，没有手写 Module）。
- 网络层是 Retrofit + OkHttp + kotlinx.serialization，接口前缀为 IDCSMART V10 的 `console/v1/`。
- 本地持久化只有 DataStore Preferences（token、应用锁、玻璃档位、Debug 地址覆盖），token 用 Android Keystore 的 AES-GCM 加密封装。
- 第三方网页能力（三方支付表单、实名验证页、VNC）由内置 `WebViewActivity` 承载，其余全部为原生 Compose 页面。

```
┌──────────────────────────── feature/ ────────────────────────────┐
│  auth   home   commerce   host   ticket   account   content ...  │
│  每个页面 = XxxScreen.kt（Compose）+ XxxViewModel.kt（StateFlow）  │
└───────────────────────────────┬──────────────────────────────────┘
                                │ 调用 Repository / Api
┌───────────────────────────────▼──────────────────────────────────┐
│                            core/                                 │
│  config      AppConfig / ConfigRepository（assets + Debug 覆盖）   │
│  network     ApiClient / ApiResponse / AuthInterceptor / 401 事件  │
│  auth        AuthApi / TokenStore / SecretBox / AppLockStore      │
│  account     账号资料、安全、余额、API Key、日志、SSH、子账户、实名  │
│  commerce    商品、配置、购物车、结算、支付、订单                   │
│  host        产品（云主机/独立服务器）基础能力、续费、升降级        │
│  ticket      工单                                                  │
│  content     公告 / 帮助 / 新闻 / 文件下载                          │
│  plugin      可选插件接口（优惠码、流量包、卡密、退款、提现…）       │
│  web         WebViewActivity / Cookie 注入与 scheme 拦截            │
│  ui          Routes / AppNav / AppShell / DeepLink / glass / theme │
└───────────────────────────────────────────────────────────────────┘
```

## 启动流程

`MainActivity.onCreate` 依次做四件事：

1. 读取玻璃档位：`GlassSettingsStore.mode / autoDowngrade` + `DevicePerformance.detect()`，经
   `resolveGlassQuality(...)` 得到最终 `GlassQuality`，传给 `IdcTheme(glassQuality)` 并写入 `LocalGlassQuality`。
2. `configRepository.applyStoredOverride()`（Debug 长按 Logo 保存的临时服务器地址）→ `tokenStore.load()` →
   `appLockStore.load()` → `glassSettings.load()`。
3. 根据状态切换根界面：
   - 未加载完 → 居中进度条；
   - 有 token 且处于锁定状态 → `AppLockScreen`（生物识别 / 锁屏密码，可退出登录）；
   - 其余 → `AppNav(startLoggedIn, deepLink)`。
4. 启动后帧率看门狗：自动档且非精简版时，`measureAverageFrameMillis() > 24ms` 就调用
   `glassSettings.recordAutoDowngrade()` 降一档并记住。

`App.onStop`（ProcessLifecycleOwner）在已登录时把 `AppLockStore` 置为锁定，所以从后台回来会先要求解锁。

深链入口在 `MainActivity.onNewIntent` 与 `onCreate`：`DeepLink.parse(intent.data)` 的结果存入
`pendingDeepLink`，由 `AppShell` 的 `LaunchedEffect(deepLink)` 在登录 / 解锁完成后分发到对应 Tab。

## 导航

- 路由定义在 `core/ui/Routes.kt`，`core/ui/AppNav.kt` 组装 `NavHost`（登录流 + 主界面）。
- `core/ui/AppShell.kt` 是登录后的主壳：
  - 宽度 < 600dp：底部悬浮胶囊导航 `GlassTabBar`（完整液态玻璃 / 标准玻璃）或 Material3 `NavigationBar`（精简版）；
  - 宽度 ≥ 600dp（平板 / 横屏）：左侧 `NavigationRail`。
  - 五个 Tab：首页、产品、订单、工单、我的。
- 业务页面（商品详情、配置、购物车、支付、主机管理、工单详情等）都是 `AppNav` 中的独立路由，从各 Tab 的
  `pending*` 状态触发跳转，避免 Tab 内部再嵌一套导航。

## 网络层

- `core/config/AppConfig.kt`：`base_url`、`site_name`、`aes_key`、`aes_iv`、`allow_cleartext`，
  派生属性 `apiBase = baseUrl + "console/v1/"`。配置来自 `assets/app_config.json`。
- `core/network/ApiClient.kt`：OkHttp（连接 15s / 读写 20s），`AuthInterceptor` 自动附加
  `Authorization: Bearer <token>`；任何 `401` 都会通过 `SessionEvents.notifyUnauthorized()` 广播，
  由上层回到登录页。JSON 解析 `ignoreUnknownKeys = true`、`explicitNulls = false`、`coerceInputValues = true`，
  兼容服务端增删字段。
- `core/network/ApiResponse.kt`：V10 统一响应 `{status, msg, data, code}`，`status == 0` 表示成功，
  业务失败抛 `ApiException(status, msg)`。
- 各业务域在 `core/<domain>/` 下成对出现 `XxxApi.kt`（Retrofit 接口）、`XxxModels.kt`（`@Serializable` 数据类）、
  `XxxRepository.kt`（对 ViewModel 暴露 Flow / suspend 结果，统一错误文案）。
- 云主机 / 独立服务器模块接口（`remf_cloud` / `remf_dcim` 的动态路径）通过 `HostApi` 的
  `getRaw / postRaw / putRaw / deleteRaw(@Url)` 调用，前缀由产品的模块类型决定。

## 认证与安全

- 登录：`core/auth/AuthRepository.kt`。密码用 `AesPasswordCipher`（AES-128-CBC + Base64）加密提交，
  密钥来自 `app_config.json` 的 `aes_key / aes_iv`，需与服务端 `config/idcsmart.php` 一致。
- 二次验证：异地登录触发安全验证（操作密码 / 邮箱码 / 手机码 / 实名验证）；实名验证调用
  `login/exception/certification/create`，在 WebView 中打开返回的验证页，返回后轮询 `.../status`。
- Token 存储：`core/auth/TokenStore.kt` 用 DataStore 保存，内容经 `SecretBox.seal()` 加密；
  正式实现是 `AndroidKeystoreSecretBox`（AES-GCM，密钥在 Android Keystore 中，不出安全硬件）。
- 敏感操作密码：云主机关机 / 重装 / 重置密码等需要操作密码的接口，统一走 `verifyOperatePassword` 流程。
- 应用锁：`core/auth/AppLockStore.kt` + `core/ui/AppLockScreen.kt`，BiometricPrompt（指纹 / 面容）优先，
  失败回退锁屏密码；设备未设置锁屏时开关不可用。

## 液态玻璃 UI

全部在 `core/ui/glass/`，档位定义在 `GlassQuality.kt`：

| 档位 | 卡片 | 底部导航 |
|---|---|---|
| 完整液态玻璃 `FULL` | `GlassSurface`：`RenderEffect` 背景模糊 + 边缘高光 + 投影 | `GlassTabBar`：透镜弹性滑动 + 放大回落 + 折射涟漪 |
| 标准玻璃 `STANDARD` | 同上 | 透镜仅弹性滑动 |
| 精简版 `LITE` | Material3 原生 `Card` | Material3 `NavigationBar` |

- `DevicePerformance.detect()` 按 Android 版本、内存、核心数、SoC / 机型白名单判定默认档位（API < 31 直接精简版）。
- `GlassBackdrop.kt` 把纯白全屏背景缓存成一张 `ImageBitmap`，通过 `LocalGlassBackdrop` 提供给 `GlassSurface`。
- `FrameMonitor.kt` 提供 `measureAverageFrameMillis()`，用于启动后的自动降档。
- `GlassSettingsStore.kt` 用 DataStore 保存用户模式（自动 / 完整 / 标准 / 精简）和自动降档次数。
- 页面代码统一 `import com.mianyupro.client.core.ui.glass.Card`，精简版自动回退到 Material3。
- `GlassTabBar.kt` 的折射实现：切换时把条目内容在透镜路径内按 16 条横带逐带重绘，每带水平偏移为
  `幅度 × sin(带位置 × 1.5 × 2π − 相位) × 边缘权重`，幅度 14dp 在 620ms 内线性衰减到 0；同时透镜先放大到
  1.14 倍再回落（220ms + 300ms）。没有用 `GraphicsLayer` 录制，靠 `ContentDrawScope.drawContent()` 在
  `clipRect + translate` 内重复绘制实现。

## WebView 边界

`core/web/WebViewActivity.kt` + `WebCookieBridge.kt` 负责：

- 把当前登录态 Cookie 注入 WebView（VNC、实名验证、部分三方页面依赖登录态）；
- 拦截 `alipays://`、`weixin://` 唤起手机支付 App，返回后由支付页轮询订单状态；
- 其余页面一律原生实现，WebView 仅用于必须由服务端渲染的页面。

## 插件兼容策略

IDCSMART V10 的不少能力由插件提供（工单、优惠码、流量包、卡密充值、自动续费、自助停用 / 退款、余额提现、
子账户、实名认证）。App 的策略是：

- 所有插件接口集中在 `core/plugin/PluginRepository.kt`，按接口返回的“未安装 / 未启用”类错误识别为
  `PluginUnavailable`；
- 入口在对应页面按需隐藏或提示“暂不可用”，不影响核心下单 / 支付 / 管理流程；
- 具体插件清单和缺失时的表现见 README 的“插件依赖一览”与 `docs/FORK_GUIDE.md`。

## 测试

`app/src/test/` 为纯 JVM 单元测试（JUnit4 + MockWebServer + coroutines-test），覆盖：

- `AesPasswordCipherTest`：密码 AES 加密格式；
- `AppConfigTest`：配置解析与 `apiBase` 拼接；
- `ApiClientTest`：Bearer 注入、401 事件、JSON 容错；
- `DeepLinkTest`：自定义 scheme 与 HTTPS 深链解析；
- `GatewayIconResolverTest`：支付方式图标匹配规则；
- `GlassQualityTest`：自动降档与模式覆盖；
- `WebCookieBridgeTest`：WebView Cookie 注入；
- `CardRechargeParsingTest` / `FlowPacketParsingTest`：卡密、流量包接口数据解析。

构建命令：`./gradlew :app:testDebugUnitTest :app:assembleDebug`。

## 二次开发指引

- 新页面：在 `feature/<模块>/` 新建 `XxxScreen.kt` + `XxxViewModel.kt`，在 `Routes.kt` 加路由，在
  `AppNav.kt` 注册 composable。
- 新接口：在 `core/<域>/XxxApi.kt` 加 Retrofit 方法 + `XxxModels.kt` 数据类，经 Repository 暴露给 ViewModel。
- 新深链：`core/ui/DeepLink.kt` 增加类型与解析，`AppShell.kt` 分发到对应 Tab 的 `pending*` 状态。
- 新支付图标：`core/ui/gateway/GatewayIconResolver.kt` 加关键词，图标资源放 `res/drawable/gateway_*.xml`。
- 新玻璃参数：`core/ui/glass/GlassTabBar.kt` 顶部常量（时长、曲线、折射带数 / 波数 / 最大幅度）。
