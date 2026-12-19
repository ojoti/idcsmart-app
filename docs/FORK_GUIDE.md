# Fork 指南：把它变成你自己的 App

本文完整说明从拿到源码到发布自己 App 的全部改动点，均无需改动业务代码。

## 0. 前提

- 服务端：IDCSMART V10（前台 `console/v1` 接口）。
- 客户端环境：JDK 17、Android SDK（platform 35、build-tools 35.0.0）。
- 你的站点至少启用：商品、订单、支付网关；如使用云主机/独立服务器，安装 mf_cloud / mf_dcim 模块；如需工单，安装 idcsmart_ticket 插件。
- 可选扩展插件：优惠码 `promo_code`（`public/plugins/addon/promo_code/`）、流量包 `idcsmart_flow_packet`（`public/plugins/addon/idcsmart_flow_packet/`）、产品自动续费 `idcsmart_renew`、卡密充值 `idcsmart_card_recharge`、自助停用/退款 `idcsmart_refund`、余额提现 `idcsmart_withdraw`、子账户 `idcsmart_sub_account`、实名认证 `idcsmart_certification`（实名认证还需在 `public/plugins/certification/<name>/` 启用至少一个认证接口插件，如智简魔方-芝麻信用；异地登录选择实名验证时也依赖它）。

## 1. 站点地址与加密参数

编辑 `app/src/main/assets/app_config.json`：

| 字段 | 说明 |
|---|---|
| `base_url` | 站点根地址，必须以 `/` 结尾（子目录部署写全，如 `https://example.com/idc/`） |
| `site_name` | 显示在登录页与首页的站点名 |
| `aes_key` / `aes_iv` | 与服务端 `config/idcsmart.php` 的 `aes.key` / `aes.iv` 一致（默认 `idcsmart.finance` / `9311019310287172`） |
| `allow_cleartext` | HTTP 站点为 true；纯 HTTPS 建议 false |

> 加密参数只影响登录密码提交（AES-128-CBC + Base64）。若登录一直提示"请输入密码"，先核对这里。

## 2. 品牌替换

| 项目 | 文件 | 说明 |
|---|---|---|
| 应用名 | `res/values/strings.xml` → `app_name` | 桌面显示名 |
| Logo | `res/drawable/ic_logo_placeholder.xml` | 登录页与图标；可替换为你的 PNG（建议同时生成 mipmap 启动图标） |
| 主色 | `core/ui/theme/Theme.kt` | Compose 主题色 |
| 状态栏/背景 | `res/values/colors.xml` | 系统栏颜色 |
| 包名 | `app/build.gradle.kts` | `namespace` 与 `applicationId`，上架前修改 |
| 深链域名 | `app/build.gradle.kts` → `manifestPlaceholders["deepLinkHost"]` | 启用 `https://你的域名/app/host/1` 深链（默认 `localhost`）；`idcsmart://` 自定义 scheme 无需配置 |
| 支付图标 | `res/drawable/gateway_*.xml` | 微信/支付宝/钱包/银行/通用 |

## 3. 支付方式

- App 从站点接口读取已启用的支付网关，余额支付标识为 `credit`。
- 图标自动匹配：插件标识或标题含"微信/支付宝/余额/银行"即显示对应图标；规则在
  `core/ui/gateway/GatewayIconResolver.kt`。
- 三方支付以服务端返回的 HTML 表单在 WebView 中执行，并拦截 `alipays://`、`weixin://`
  唤起手机上的支付 App；返回后轮询订单状态。
- 如需调整图标或新增网关类型，见 README 的"支付图标"一节。

## 3.5 深链与可选推送

深链（解析逻辑 `core/ui/DeepLink.kt`，分发在 `core/ui/AppShell.kt`）：

- 自定义 Scheme：`idcsmart://host/{id}`、`idcsmart://order/{id}`、`idcsmart://ticket/{id}`、`idcsmart://product/{id}`。已在 `AndroidManifest.xml` 注册，无需任何配置即可使用。
- HTTPS：`https://<deepLinkHost>/app/...`（也支持站点在子目录，如 `https://你的域名/idc/app/host/1`）。把 `app/build.gradle.kts` 中的 `manifestPlaceholders["deepLinkHost"]`（默认 `localhost`）改成你的站点域名后重新打包。
- 如需 Android 12+ 点击 HTTPS 链接免选择直接进 App（App Links 自动验证），在 `MainActivity` 的 HTTPS intent-filter 加 `android:autoVerify="true"`，并在站点根目录提供 `https://<域名>/.well-known/assetlinks.json`（包含 Release 签名证书的 SHA-256 指纹与包名）。
- 未登录/应用锁定状态收到深链时，会先完成登录或解锁再跳到目标页面。
- 扩展新路由：在 `DeepLink` 中增加类型与解析分支，在 `AppShell` 的 `LaunchedEffect(deepLink)` 中分发到对应 Tab 的 pending 参数。

可选推送（v1 未内置，按规划仅站内拉取）：

- IDCSMART V10 服务端没有标准推送接口，因此仓库默认不接入任何推送 SDK。
- 接入建议：FCM / 厂商推送（或自建长连接）在 App 内新增对应的 Service/回调，把推送载荷解析为深链字符串（如 `idcsmart://ticket/123`）并传给 `MainActivity` 的 `onNewIntent` 同一套处理（`pendingDeepLink`），即可复用现有页面跳转。
- 推送服务端需自行搭建（如服务端 Webhook / 定时任务把工单回复、订单变更、到期提醒推给推送网关）；`google-services.json`、厂商推送密钥等由 Fork 者自行申请，勿提交到仓库。

## 3.6 界面效果（液态玻璃）

App 启动时按设备性能自动选择液态玻璃档位，用户可在"我的 → 界面效果"手动覆盖。相关文件都在 `core/ui/glass/`：

| 文件 | 作用 |
|---|---|
| `DevicePerformance.kt` | 采集设备型号、SoC、内存、核心数并判定档位 |
| `GlassQuality.kt` | 档位与用户模式定义、`resolveGlassQuality` 合并自动降档 |
| `GlassSettingsStore.kt` | DataStore 保存用户选择与自动降档次数 |
| `GlassBackdrop.kt` | 纯白全屏背景（缓存为一张 `ImageBitmap`）与 `LocalGlassBackdrop` |
| `GlassSurface.kt` | 玻璃卡片（`RenderEffect` 背景模糊 + 边缘高光 + 投影）与 `Card` 替身 |
| `GlassTabBar.kt` | 底部悬浮胶囊导航：选中透镜弹性滑动 + 放大回落 + 折射涟漪 |
| `FrameMonitor.kt` | 启动后测平均帧时间，超过 24ms 触发自动降档 |

- 想改分档规则：调整 `DevicePerformance.detect()`（阈值与 `FlagshipSocPrefixes` / `FlagshipModelKeywords` 列表）。
- 想整体关闭玻璃：把 `core/ui/theme/Theme.kt` 中 `IdcTheme` 的默认 `glassQuality` 改为 `GlassQuality.LITE`，或让 `MainActivity` 固定传 `GlassQuality.LITE`。
- 想改背景：`GlassBackdrop.kt` 的 `renderBackdrop()`（当前是纯白，可换成渐变或图片）。
- 想改底部导航的滑动节奏：`GlassTabBar.kt` 顶部的 `SlideEasing` / `GrowEasing`、透镜尺寸与 `BarHeight`。
- 页面卡片默认通过 `import com.mianyupro.client.core.ui.glass.Card` 接入；精简版会自动回退到 Material3 原生卡片。
- 玻璃卡片模糊依赖 Android 12（API 31）以上的 `RenderEffect`，更低版本自动使用精简版。

## 4. 构建与签名

```bash
# 生成签名（保管好 jks 与密码，不要提交到仓库）
keytool -genkeypair -keystore keystore/idcsmart-release.jks -alias idcsmart \
  -keyalg RSA -keysize 2048 -validity 36500 \
  -storepass <密码> -keypass <密码> -dname "CN=<你的名称>"

# 写入 keystore.properties（已在 .gitignore）
# storeFile=keystore/idcsmart-release.jks
# storePassword=<密码>
# keyAlias=idcsmart
# keyPassword=<密码>

./gradlew :app:assembleRelease
```

产物：`app/build/outputs/apk/release/app-release.apk`。

> 仓库默认 `isMinifyEnabled = false`；如需混淆，开启后补充 keep 规则并回归支付/反射相关逻辑。

## 5. 发布前自检

- [ ] 登录/注册/找回密码可用
- [ ] 异地登录安全验证可用（操作密码/验证码/实名验证；实名验证含验证页打开与状态轮询）
- [ ] 商品可以配置并下单（含自定义字段、优惠码预览抵扣、库存显示）
- [ ] 购物车可批量删除已选商品、可为单品应用/移除优惠码
- [ ] 产品详情可查看专属优惠码（启用 promo_code 插件时）
- [ ] 产品详情自动续费开关可开启/关闭（启用 idcsmart_renew 插件时；一次性/按需计费产品不显示）
- [ ] 余额支付后订单状态变为已支付、产品正常开通
- [ ] 流量包可查看我的流量包、选择产品购买并支付（含固定/自定义容量、图形验证码触发与有效期显示）
- [ ] 云主机电源、重装、VNC 可用（操作密码已设置）
- [ ] 云主机高级管理可用：磁盘挂载/卸载/扩容/购买、快照与备份创建/还原/删除、快照/备份额度调整、流量包查看与购买、VPC 网络增删改与切换、NAT 转发/建站、附加 IP、防御升级、配置升级、套餐升降级、远程连接
- [ ] 独立服务器高级管理可用：常用配置升级（IP/带宽/流量/防御/选配硬件）、防御升级、远程连接、重装状态查询、重启 VNC
- [ ] 工单可创建、回复、关闭
- [ ] 账户改密、换绑手机/邮箱可用
- [ ] SSH 密钥可添加、编辑、删除
- [ ] 产品停用 / 退款申请可用（含安全验证与取消申请）
- [ ] 余额提现可申请并查看记录
- [ ] 子账户可创建、编辑、启用/停用、删除，权限与可见产品分配正确
- [ ] 实名认证可提交（个人/企业，含图片上传与自定义资料项）；付费接口可下单支付，第三方验证页可打开并回跳刷新状态
- [ ] 文件下载、意见反馈、方案咨询、首页产品搜索可用
- [ ] 充值与余额记录、续费/升降级订单可正常创建并支付
- [ ] 余额充值页出现"卡密充值"入口，卡密兑换成功、余额更新且充值记录正确（启用 idcsmart_card_recharge 插件并开启卡密充值功能时）
- [ ] 公告、帮助中心、新闻动态可正常加载
- [ ] 应用锁可开启/关闭；退到后台再回来需指纹/面容/锁屏密码解锁（设备未设置锁屏密码时开关不可用）
- [ ] 深链可用：`adb shell am start -a android.intent.action.VIEW -d "idcsmart://host/17"`（或 order/ticket/product）登录后直达对应详情页；配置 `deepLinkHost` 后 `https://域名/app/...` 同样生效
- [ ] 平板 / 横屏（宽度 ≥ 600dp）显示左侧导航栏，竖屏显示底部导航，旋转屏幕不丢失当前 Tab
- [ ] "我的 → 界面效果"可切换档位并即时生效；低端机默认精简版、旗舰机默认完整液态玻璃；卡顿设备会自动降档
- [ ] HTTP/HTTPS 均按预期工作；Release 包无明文敏感日志

## 6. 常见问题

| 现象 | 处理 |
|---|---|
| 登录提示"请输入密码" | `aes_key/aes_iv` 与服务端不一致 |
| 所有请求失败 | `base_url` 错误、站点未启动、或防火墙拦截 |
| HTTP 请求被拒 | `allow_cleartext=true` 且 `network_security_config.xml` 允许明文 |
| 异地登录被拦 | 站点开启登录 IP 校验，按弹窗完成安全验证 |
| 云主机操作提示操作密码 | 在站点账户中设置操作密码后重试 |
| 管理页看不到"高级管理" | 仅 mf_cloud / mf_dcim 模块实例提供；上游财务实例（remf_finance）不支持 |
| 高级管理下单后跳转支付 | 正常流程：创建订单后在 App 内支付页完成支付，回到产品详情查看状态 |
| 工单/公告入口缺失 | 服务端未安装对应插件 |
| 停用/提现入口缺失或提示暂不可用 | 服务端未安装 idcsmart_refund / idcsmart_withdraw 插件 |
| 优惠码不可用/无抵扣 | 服务端未启用 `public/plugins/addon/promo_code/` 优惠码插件 |
| 流量包提示"暂不可用" | 服务端未安装或未启用 `idcsmart_flow_packet` 插件，或插件目录层级不正确（`route.php` 需直接位于 `public/plugins/addon/idcsmart_flow_packet/`） |
| 产品详情看不到自动续费开关 | 服务端未启用 `idcsmart_renew` 插件，或产品为一次性/按需计费（不支持自动续费） |
| 充值页没有"卡密充值"入口或提示"未开启" | 服务端未安装或未启用 `idcsmart_card_recharge` 插件，或在后台未开启卡密充值功能 |
| 子账户/实名认证提示暂不可用 | 服务端未安装 idcsmart_sub_account / idcsmart_certification 插件；实名认证还需在后台启用至少一个认证接口插件（public/plugins/certification/） |

## 7. 二次开发提示

- 网络层：`core/network/ApiClient.kt`（统一超时与 401 处理）。
- 认证：`core/auth/AuthRepository.kt`（登录参数、二次验证、验证码）。
- 配置：`core/config/ConfigRepository.kt`（assets 配置 + Debug 地址覆盖）。
- WebView：`core/web/WebViewActivity.kt`（Cookie 注入与 scheme 拦截）。
- 新页面按 `feature/<模块>/` 新建 Screen + ViewModel，路由在 `core/ui/Routes.kt`。
- 主壳与适配：`core/ui/AppShell.kt`（底部导航 / 宽屏 NavigationRail、深链分发）；应用锁：`core/auth/AppLockStore.kt` + `core/ui/AppLockScreen.kt`（DataStore 标记 + BiometricPrompt / 锁屏密码兜底）。
- 深链解析：`core/ui/DeepLink.kt`（纯字符串解析，可单测）。
- 界面效果：`core/ui/glass/`（档位判定、玻璃卡片、帧时间监测）；设置页 `feature/account/AppearanceScreen.kt`。