# 客户中心 · IDCSMART V10 安卓客户端

面向 [IDCSMART V10](https://docs.idcsmart.com/docs/V10业务系统API) 业务系统的原生安卓客户端（Kotlin + Jetpack Compose）。
一套代码可服务任意 V10 站点：**改配置、换品牌、重新打包**，即成为你自己的 App。

- 开源协议：Apache License 2.0
- 包名：`com.mianyupro.client`（可改）
- 最低系统：Android 8.0（API 26）

## 功能

已规划 / 已实现（Phase 1 / Phase 2）：
- 登录（密码/验证码）、注册、找回密码、图形验证码、异地登录安全验证（含实名验证方式：打开第三方验证页 + 状态轮询）
- 商品分组/列表/详情、配置选购、商品自定义字段（文本/链接/密码/多行/下拉/勾选/说明）、实时库存显示、购物车、结算
- 优惠码：配置页输入并实时预览抵扣、单品优惠码（购物车应用/移除）、产品详情展示专属优惠码
- 购物车批量删除已选商品
- 余额支付（`gateway=credit`）、支付宝/微信（WebView + App 唤起）、银行转账（提交支付凭证）、充值
- 订单列表/详情/删除/批量删除/变更支付方式/交易记录、按需计费订单合并支付
- 产品列表/详情、续费、升降级、按需计费与包年包月互转、自动释放时间设置、自动续费开关（idcsmart_renew）
- 自助停用 / 退款（到期停用、立即停用，退款金额预估、安全验证、取消申请）
- 余额提现（按站点规则申请、手续费预估、提现记录）
- 子账户管理（idcsmart_sub_account）：创建 / 编辑 / 启用停用 / 删除，权限树、可见产品、通知设置
- 实名认证（idcsmart_certification）：个人 / 企业认证、自定义资料项与图片上传、付费认证订单、第三方验证页（WebView）与状态轮询
- 云主机（mf_cloud）与独立服务器（mf_dcim）原生管理：开关机、重启、重装、重置密码、救援、VNC、监控
- 云主机高级管理：磁盘管理（挂载/卸载/购买/扩容）、快照与备份（创建/还原/删除、额度调整）、流量包、VPC 网络、NAT 转发/建站、附加 IP（IPv4/IPv6）、防御升级、配置升级（CPU/内存/带宽/流量/防御）、套餐升降级、远程连接（模拟物理机运行）
- 流量包（idcsmart_flow_packet）：按产品查看我的流量包（有效/已过期、有效流量合计），选择产品购买流量包（固定容量 / 自定义容量按量计费、有效期、月限购与库存提示），未支付订单达阈值时自动启用图形验证码，下单后进入支付；免费流量包直接发放
- 卡密充值（idcsmart_card_recharge）：在余额充值页使用卡号卡密直接充值余额、查看卡密充值记录（后台开启后显示入口）
- 独立服务器高级管理：常用配置升级（公网 IP/带宽/流量/防御/选配内存硬盘显卡）、按 IP 防御升级、远程连接、系统重装状态查询、重启 VNC
- 账户资料、改密、余额记录、操作密码、API 密钥、SSH 密钥、流量预警、操作日志
- 应用锁：在"我的-安全设置"开启后，每次从后台回到 App 需验证指纹/面容或锁屏密码（未设置锁屏密码的设备不可开启）
- 深链直达：`idcsmart://host/123`、`idcsmart://order/123`、`idcsmart://ticket/123`、`idcsmart://product/123`（以及 `https://站点域名/app/...`），未登录时先登录再跳转
- 平板 / 横屏适配：屏幕宽度 ≥ 600dp 时自动改为左侧 NavigationRail 导航，普通竖屏保持底部导航
- 液态玻璃 UI：启动时按设备型号、内存与处理器自动分档（完整液态玻璃 / 标准玻璃 / 精简版），卡顿时自动降档；可在"我的-界面效果"手动指定
- 首页产品全局搜索（按主机名/产品名/ID，直达产品详情）
- 文件下载（按文件夹筛选，调用系统浏览器下载）、意见反馈、方案咨询
- 工单（idcsmart_ticket）：列表、详情、回复、附件、关闭
- 公告、帮助中心（可搜索）、新闻动态（原生列表 + 富文本详情，支持上一篇/下一篇）
- 支付图标按名称自动匹配（微信/支付宝/余额/银行）

> 当前仓库已完成 Phase 3 体验增强（应用锁、深链、平板/横屏适配、液态玻璃 UI、可选推送说明），功能进度以 `docs/superpowers/plans/` 与实际代码为准。

## 快速开始

1. 安装 JDK 17 与 Android SDK（命令行即可，无需 Android Studio）：

```bash
# SDK 建议放在短路径，如 F:\android-sdk
sdkmanager "platform-tools" "platforms;android-35" "build-tools;35.0.0"
```

2. 在 `local.properties` 写入本机 SDK 路径：

```properties
sdk.dir=F\:\\android-sdk
```

3. 构建：

```bash
./gradlew :app:assembleDebug     # 调试包
./gradlew :app:assembleRelease   # 发布包（需先配置签名，见下）
```

## 接入自己的站点（三步）

### 第一步：改站点地址

编辑 `app/src/main/assets/app_config.json`：

```json
{
  "base_url": "https://你的站点域名/",
  "site_name": "你的站点名称",
  "aes_key": "idcsmart.finance",
  "aes_iv": "9311019310287172",
  "allow_cleartext": true
}
```

- `base_url` 必须以 `/` 结尾；站点部署在子目录时写完整路径，如 `https://example.com/idc/`。
- `aes_key` / `aes_iv` 对应 V10 服务端 `config/idcsmart.php` 的 `aes` 配置。默认值与官方一致；若你的站点修改过，请同步。
- `allow_cleartext`：站点是 HTTP 时保持 true；仅 HTTPS 时建议改 false（同时把 `app/src/main/res/xml/network_security_config.xml` 的 `cleartextTrafficPermitted` 改为 false）。

调试小技巧：Debug 包在登录页**长按 Logo** 可临时修改服务器地址（保存于本机，不影响配置）。

### 第二步：换品牌

| 内容 | 位置 |
|---|---|
| 应用名 | `app/src/main/res/values/strings.xml` → `app_name` |
| Logo / 启动图标 | `app/src/main/res/drawable/ic_logo_placeholder.xml`（矢量，可替换为 PNG/自适应图标） |
| 主题色 | `app/src/main/java/com/mianyupro/client/core/ui/theme/Theme.kt`（Compose）与 `res/values/colors.xml`（系统栏/背景） |
| 包名（可选） | `app/build.gradle.kts` 的 `namespace` 与 `applicationId` |

### 第三步：打包发布

生成签名（一次即可，务必备份 keystore 与密码）：

```bash
keytool -genkeypair -keystore keystore/idcsmart-release.jks -alias idcsmart \
  -keyalg RSA -keysize 2048 -validity 36500 \
  -storepass 你的密码 -keypass 你的密码 -dname "CN=Your Name"
```

在 `keystore.properties`（不入库）中填写：

```properties
storeFile=keystore/idcsmart-release.jks
storePassword=你的密码
keyAlias=idcsmart
keyPassword=你的密码
```

然后 `./gradlew :app:assembleRelease`，产物在 `app/build/outputs/apk/release/`。

## 支付图标会自动匹配

支付方式列表来自站点接口，App 内置图标库按名称自动识别，无需在后台配置图标。规则在
`core/ui/gateway/GatewayIconResolver.kt`：

| 关键词（插件标识 name 或标题 title） | 图标 |
|---|---|
| `wx` / `wechat` / `weixin` / `微信` | 微信绿 |
| `ali` / `alipay` / `支付宝` | 支付宝蓝 |
| `credit` / `balance` / `余额` | 钱包 |
| `bank` / `transfer` / `银行` / `转账` | 银行 |
| 其他 | 通用支付 |

- 匹配顺序：先看插件标识（如 `WxPay`、`AliPayDmf`），再看显示标题。
- 换图标：替换 `app/src/main/res/drawable/gateway_*.xml`（或换成 PNG 并改 `GatewayIcon.kt` 引用）。
- 新增网关：在 `GatewayIconResolver` 的关键词列表加一行即可。

## 界面效果（液态玻璃）

App 启动时自动检测设备性能并选择液态玻璃档位，用户可在"我的 → 界面效果"手动覆盖。

| 档位 | 效果 |
|---|---|
| 完整液态玻璃 | 玻璃卡片背景模糊 + 底部胶囊导航透镜弹性滑动、放大回落与折射涟漪 |
| 标准玻璃 | 玻璃卡片背景模糊；透镜仅滑动，关闭放大回落与折射涟漪 |
| 精简版 | 关闭玻璃效果，使用经典实心卡片与 Material3 底部导航 |

视觉基调：纯白背景、玻璃本体纯透明（仅边缘高光与柔和投影），不做色散。

底部导航（`core/ui/glass/GlassTabBar.kt`）：悬浮胶囊 + 选中项透镜，切换时透镜以 550ms 弹性曲线滑到新位置，同时先放大到 1.14 倍再回落。

自动检测规则（`core/ui/glass/DevicePerformance.kt`）：

- Android 12 以下（API < 31，无 `RenderEffect`）、低内存设备、内存 < 4GB 或 CPU ≤ 4 核 → 精简版
- 8 核以上，且（旗舰 SoC / 旗舰机型 且内存 ≥ 8GB）或内存 ≥ 12GB → 完整液态玻璃
- 其余设备 → 标准玻璃
- 运行中若平均帧时间超过 24 毫秒，自动降一档并记住结果（仅"自动检测"模式生效；手动指定档位不降档）

想关闭玻璃效果：把"我的 → 界面效果"改成"精简版"，或在 `core/ui/theme/Theme.kt` 把 `IdcTheme` 的默认 `glassQuality` 改为 `GlassQuality.LITE`。

## 深链（从外部直接打开 App 页面）

支持两种形式，解析逻辑在 `core/ui/DeepLink.kt`：

| 目标页面 | 自定义 Scheme（无需配置，始终可用） | HTTPS 深链（需配置 deepLinkHost） |
|---|---|---|
| 产品详情（云主机/独立服务器） | `idcsmart://host/123` | `https://你的域名/app/host/123` |
| 订单详情 | `idcsmart://order/123` | `https://你的域名/app/order/123` |
| 工单详情 | `idcsmart://ticket/123` | `https://你的域名/app/ticket/123` |
| 商品详情 | `idcsmart://product/123` | `https://你的域名/app/product/123` |

- 示例：`adb shell am start -a android.intent.action.VIEW -d "idcsmart://host/17"`。
- 未登录或应用锁定时会先完成登录/解锁，再跳到目标页面；App 已在前台时也能响应（`singleTop` + `onNewIntent`）。
- HTTPS 深链的域名在 `app/build.gradle.kts` 的 `defaultConfig` 中修改：`manifestPlaceholders["deepLinkHost"] = "localhost"`（同时匹配 http/https；HTTPS 链接需站点配置 App Links 或用户手动允许打开，见 `docs/FORK_GUIDE.md`）。
- 站内网页（如工单列表、公告）如要跳到 App，可用 `intent://` 或上述自定义 scheme。

## 可选推送（v1 未内置）

按规划 v1 不集成推送 SDK，订单/工单/到期提醒通过站内拉取（首页提醒、列表刷新）。Fork 者如需推送，可参考 `docs/FORK_GUIDE.md` 的"可选推送接入"一节自行接入，并复用上面的深链直接打开对应页面。

## 常见问题

- **登录提示"请输入密码"**：接口要求密码 AES 加密后提交，本 App 已内置；该提示通常表示 `aes_key/aes_iv` 与服务端不一致。
- **HTTP 站点请求失败**：确认 `allow_cleartext=true` 且 `networkSecurity_config.xml` 允许明文；正式环境建议开启 HTTPS。
- **异地登录要验证**：站点开启了登录 IP 校验时，App 会弹出安全验证（操作密码/邮箱码/手机码/实名验证）。选择实名验证时，App 打开第三方验证页并在返回后轮询状态，通过后自动登录；若站点同时开启登录图形验证码，需再填写图形码提交。
- **敏感操作提示操作密码**：云主机电源/重装/重置密码等接口要求操作密码；在"我的-安全设置"设置后再操作。
- **某些入口看不到**：插件（工单/公告/帮助等）未安装时对应功能不会出现，属正常现象。
- **看不到"高级管理"**：仅云主机（`mf_cloud`）与独立服务器（`mf_dcim`）实例的管理页提供高级管理；上游财务实例（`remf_finance`）不支持这些接口，入口会自动隐藏。若接口提示模块未配置，请检查对应产品/线路的可选配置（磁盘类型、快照/备份额度、带宽/流量选项等）。
- **停用/提现/子账户/实名认证提示"暂不可用"**：服务端未安装 `idcsmart_refund` / `idcsmart_withdraw` / `idcsmart_sub_account` / `idcsmart_certification` 插件；实名认证还需在后台配置并启用至少一个认证接口插件（`public/plugins/certification/`）。
- **优惠码提示"不可用"或配置页不显示抵扣**：服务端未启用官方优惠码插件（`public/plugins/addon/promo_code/`）。产品详情里的"优惠码"卡片来自该插件的专属优惠码接口，未启用时自动隐藏。
- **流量包提示"暂不可用"**：服务端未安装或未启用 `idcsmart_flow_packet` 插件，或插件目录结构不正确（`route.php` 需直接位于 `public/plugins/addon/idcsmart_flow_packet/` 下）。流量包有效期为 `-1` 或 `validity_mode=traffic_cycle` 时显示为"截至上游本次流量重置"，`0` 为永久，`>0` 为有效天数。
- **实名认证第三方验证页**：提交资料后，认证接口返回的验证页面在 App 内置 WebView 中打开，返回后自动轮询认证状态并刷新结果。
- **看不到自动续费开关**：服务端未安装或未启用 `idcsmart_renew` 插件；一次性（onetime）与按需计费（on_demand）产品不支持自动续费，不显示开关。
- **余额充值页没有"卡密充值"入口**：服务端未安装或未启用 `idcsmart_card_recharge` 插件，或后台未开启卡密充值功能；未开启时卡密兑换接口会返回"卡密充值功能未开启"。
- **VNC**：VNC 画面由模块自带网页提供，App 通过内置 WebView 承载，这是唯一依赖网页的功能。
- **应用锁**：在"我的-安全设置"开启；开启后 App 退到后台再回来（或冷启动）需要验证指纹、面容或锁屏密码。设备未设置锁屏密码/未录入生物特征时开关不可开启。忘记验证方式可在锁屏页选择"退出登录"重新登录，或在系统设置中重新录入指纹/锁屏密码。

## 目录结构

```
app/src/main/java/com/mianyupro/client/
  core/       网络、认证、配置、UI 基础、WebView、支付图标
  feature/    认证、首页、商品、购物车、支付、订单、产品、工单、账户（含子账户、实名认证）
docs/         设计文档与实施计划（superpowers）
tools/        本机环境脚本
```

## 协议

Apache License 2.0，见 `LICENSE`。第三方组件许可见 `NOTICE`。
本项目与 IDCSMART 官方无隶属关系，使用前请确认你的站点授权与合规要求。