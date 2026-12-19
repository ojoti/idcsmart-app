# IDCSMART V10 客户中心安卓 App 设计文档

- 日期：2026-12-19
- 状态：待评审
- 开源协议：Apache License 2.0（用户所述 "AP2" 按 Apache 2.0 理解）
- 包名：`com.mianyupro.client`

## 1. 背景与目标

为 IDCSMART V10 业务系统开发一个安卓客户中心 App，最终作为**可开源成品**发布：其他 V10 站长下载源码后，修改站点地址、应用名、Logo、主题色等配置，重新构建即可作为自己的 App 使用。

目标：

1. 覆盖 V10 客户中心（前台）核心业务：认证、商品、购物车、下单支付、订单、产品（含云主机/独立服务器原生管理页）、账户、工单。
2. 桌面级原生体验：Kotlin + Jetpack Compose，不依赖站点 H5 页面（VNC 画布与支付表单除外）。
3. 开箱即用：默认配置指向开发者测试站，Fork 者只需改配置与品牌资源。
4. 分阶段交付，每阶段产出可安装、可验收的签名 APK。

非目标：

- 后台管理接口（1092 个）不做。
- 不为任意第三方模块提供通用 UI 框架；站点装载的 `mf_cloud`、`mf_dcim` 之外的新业务模块，需要单独增加原生页面。
- v1 不做系统级消息推送（仅 App 内拉取提醒）。
- 不做站内信：V10 核心没有站内信接口，"消息"仅为待支付/到期/工单待回复等业务提醒，由 App 计算。

## 2. 环境与事实基线

已核实（2026-12-19）：

| 项目 | 结论 |
|---|---|
| 测试站 | `http://localhost/`（本机 phpStudy）；真机联调用 `http://192.168.3.29/`（已验证 200） |
| 测试账号 | `buyer@test.com` / `buyer@test.com`（client_id=2） |
| API 前缀 | 前台 JSON API 为 `console/v1`，无需登录/需登录/需操作密码三档中间件 |
| 鉴权 | 登录成功返回 `data.jwt`，之后请求头 `Authorization: Bearer <jwt>`；H5 用 Cookie `idcsmart_jwt` |
| 密码传输 | **AES-128-CBC + Base64**，V10 默认 `key=idcsmart.finance`、`iv=9311019310287172`（`config/idcsmart.php`，部分站点会改，故 App 侧可配置） |
| 登录 | `POST /console/v1/login`，`type=password|code`；支持图形验证码（`captcha`+`token`）、失败 3 次后强制图形码、异常登录二次验证（操作密码/邮箱码/手机码/实名 `security_verify_*`） |
| 图形验证码 | `GET /console/v1/captcha` 返回 HTML 片段（token+图片），`GET /console/v1/common` 返回各场景是否需要图形码的开关 |
| 支付方式 | `POST /console/v1/pay`，`gateway=credit` 即余额支付；其他 gateway 来自 `GET /console/v1/gateway`（本站：AliPayDmf、WxPay、user_custom） |
| 三方支付返回 | `data.html`（第三方表单/跳转 HTML），App 用内置 WebView 渲染并处理 `alipays://`、`weixin://` scheme；`GET /console/v1/pay/:id/status` 轮询 |
| 产品模块 | `mf_cloud`（云主机）、`mf_dcim`（独立服务器）、`idcsmart_common` |
| 插件（可装） | 工单、公告、帮助、新闻、续费、退款、充值卡、提现、子账号、SSH 密钥、云产品、实名认证、推广码、赠品、AI 助手、MCP |
| 敏感操作 | `mf_cloud`/`mf_dcim` 电源、重装、重置密码、救援、VNC 需操作密码（`CheckClientOperatePassword`） |
| 消息通知 | 文档"消息通知"分类实际只有修改邮箱接口，无站内信 API |
| 本机工具链 | JDK 17、Gradle、Node 24 可用；**无 Android SDK/Studio/adb**（用户已同意安装 cmdline-tools） |

## 3. 范围与分期

### Phase 1 · 核心客户中心（可发布）

- 认证：密码登录、验证码登录、图形验证码、异常登录二次验证、注册（手机/邮箱）、忘记密码、退出、JWT 持久化。
- 首页：会员中心首页（`index`）、产品卡片、快捷入口、业务提醒（待支付订单、即将到期产品、待回复工单）、公告。
- 商品：一级/二级分组、商品列表、商品详情、配置选购（`mf_cloud`/`mf_dcim` 定制配置流）、实时计价、库存。
- 购物车与结算：购物车增删改、直接购买、确认订单。
- 支付：支付方式列表、余额支付（验收路径）、支付宝/微信（WebView + scheme）、银行转账（提交申请/上传凭证）、充值、支付状态轮询。
- 订单：列表、详情、删除、批量删除、变更支付方式、交易记录、合并按需订单。
- 产品：产品列表（含分组/首页列表）、详情、IP 详情、具体信息、备注、暂停/解除暂停、自动释放时间、按需↔包年包月转换、续费入口、升降级。
- 云主机原生页（`mf_cloud`）：详情/状态、监控图表、电源（开机/关机/重启/硬重启）、重装、重置密码、救援模式、VNC（WebView 画布）、IP/IPv6、流量、日志、升降级推荐配置。
- 独立服务器原生页（`mf_dcim`）：详情/状态、监控、电源、重装、重置密码、救援、VNC、IP、流量、防御升级、日志。
- 账户：资料、改密（旧密码/验证码）、换手机/邮箱、余额与冻结记录、操作密码、流量预警、API 密钥。
- 工单（`idcsmart_ticket`）：类型、列表、详情、回复、附件上传、关闭。
- 记录：消费记录、操作日志。
- 开源 README（Fork 配置指南：站点地址、品牌资源、支付图标、构建发布）与 Apache-2.0 LICENSE。

### Phase 2 · 模块进阶 + 插件

- `mf_cloud` 剩余：快照、备份、磁盘挂载/卸载/购买/扩容、流量包、VPC/NAT、防御、日志导出、备份配置。
- `mf_dcim` 剩余：加 IP、常用配置、按需转换等。
- 插件：续费、退款、充值卡、提现、子账号、SSH 密钥、公告/帮助/新闻、推广码、赠品、实名认证。

### Phase 3 · 体验增强

- 生物识别解锁、深链（站内 URL → App 页面）、平板/横屏适配、可选推送接入。

## 4. Fork 友好配置

### 4.1 配置文件

`app/src/main/assets/app_config.json`（运行时读取，缺省回退 `http://localhost/`）：

```json
{
  "base_url": "http://localhost/",
  "site_name": "客户中心",
  "aes_key": "idcsmart.finance",
  "aes_iv": "9311019310287172",
  "allow_cleartext": true,
  "captcha_style": "html"
}
```

- Fork 者改 `base_url` 即接入自己的站点；改 `site_name` 换站点名。
- `aes_key`/`aes_iv` 与 V10 服务端 `config/idcsmart.php` 保持一致（默认值公开，站点若改此配置需同步）。
- 调试入口：Debug 构建在登录页长按 Logo 可临时修改 base URL（保存于 DataStore，仅影响本机），方便 `localhost` / `192.168.3.29` / 内网切换。

### 4.2 品牌资源

- 应用名：`app/src/main/res/values/strings.xml`（`app_name`，默认"客户中心"）。
- Logo：`res/drawable/ic_logo_placeholder.xml` 占位矢量图，README 说明替换方式。
- 主题色：`res/values/colors.xml` + Compose 动态主题，默认深蓝 `#1F3A93` 系。
- 各 Fork 自行替换，不改代码。

### 4.3 支付图标自动匹配

支付方式列表来自 `GET /console/v1/gateway`（余额为内置 `credit`）。图标不依赖站点配置的 base64 图片，App 内置图标库，按 gateway 的 `title`/`name` 关键词自动匹配：

| 关键词（title/name，忽略大小写、中英文） | 图标 |
|---|---|
| 微信 / wechat / weixin / wx | 微信绿 |
| 支付宝 / alipay / ali | 支付宝蓝 |
| 余额 / credit / balance | 钱包 |
| 银行 / 转账 / bank / transfer | 银行 |
| 其他 | 通用支付 |

匹配逻辑：先按 `name`（插件标识，如 `WxPay`、`AliPayDmf`）匹配，再按 `title` 匹配；均未命中回退通用图标。图标为内置矢量资源，Fork 者可替换 `res/drawable/gateway_*.xml`。规则集中在 `GatewayIconResolver`，新增图标只需加一条映射。

## 4.4 开源使用文档（README 必含）

README 必须按"Fork 三步走"写清楚，任何配置都能在文档里查到位置：

1. **接入自己的站点**：改 `app/src/main/assets/app_config.json` 的 `base_url`、`site_name`；若站点改过 V10 加密配置，同步 `aes_key`/`aes_iv`。
2. **换品牌**：`strings.xml` 的 `app_name`、`res/drawable` 的 logo 占位图、`colors.xml`/Compose 主题色、启动页；`gateway_*.xml` 换支付图标。
3. **构建发布**：生成 keystore、`./gradlew assembleRelease`、`applicationId` 改名（可选）。

另含：功能清单、截图、支持的服务端版本、常见问题（HTTP 明文、登录 IP 校验、操作密码、插件未安装时入口隐藏）、二次开发入口（GatewayIconResolver 等）。

## 4.5 HTTP 与网络安全

- 测试站为 HTTP，Android 9+ 默认禁止明文，需 `networkSecurityConfig`：`allow_cleartext=true` 时放开；Release 默认仍允许（大量 V10 站点为 HTTP），README 明确风险并建议 HTTPS。
- 所有请求（含 WebView）禁用明文敏感日志；JWT 不写入日志。

## 5. 技术架构

- 语言/UI：Kotlin + Jetpack Compose（Material 3）
- SDK：minSdk 26 / targetSdk 35 / AGP 8.x / JDK 17
- 架构：单 Activity + Navigation-Compose；MVVM；Repository；StateFlow；Hilt DI
- 网络：Retrofit + OkHttp + Kotlinx Serialization；统一 `ApiResponse<T>(status, msg, data)`
- 存储：DataStore + Android Keystore（AES/GCM）加密 JWT 与敏感配置
- 图片：Coil；图表：Vico
- 包结构：

```
core/network    Retrofit、拦截器（Authorization、UA）、错误映射、重复提交处理
core/auth       AuthRepository、TokenStore、AES 密码加密、操作密码校验
core/ui         Compose 组件库（按钮、表单、空态、加载、错误、Snackbar）
core/design     主题、颜色、字体、图标
feature/auth    登录/注册/找回密码/二次验证
feature/home    首页
feature/catalog 分组/列表/详情/配置选购
feature/cart    购物车/结算
feature/pay     支付方式/发起支付/WebView 支付/轮询/充值
feature/order   订单列表/详情
feature/host    产品列表/详情/通用操作
feature/hostcloud  mf_cloud 原生页
feature/hostdcim   mf_dcim 原生页
feature/ticket  工单
feature/account 账户/安全/余额/API 密钥
```

### 5.1 认证与安全

1. 登录：`POST console/v1/login`，密码先 AES-128-CBC 加密；`common` 配置决定是否展示图形码；失败返回 `need_security_verify` 时进入对应的二次验证流程，完成后带 `security_verify_token` 重试。
2. JWT：登录返回 `data.jwt`；OkHttp 拦截器自动加 `Authorization: Bearer`；401 → 清除并跳登录；记住密码仅保存加密后的凭据（可选）。
3. 操作密码：敏感接口（mf_cloud/mf_dcim 电源、重装、重置密码、救援、VNC）由服务端 `CheckClientOperatePassword` 校验请求参数 `client_operate_password`；错误时返回 `status=400, data.operate_password=1`。App 据此弹出操作密码输入，重试时携带该参数；支持 `remember_operate_password`（服务端缓存 15 分钟）。
4. Keystore 加密存储；Root 检测不做（YAGNI）。

### 5.2 数据流

Compose Screen → ViewModel(StateFlow) → Repository → ApiService → console/v1。所有页面：Loading / Empty / Error / Content 四态。

### 5.3 WebView 使用点（仅三处）

| 场景 | 地址 | 注入 |
|---|---|---|
| 模块 VNC | 模块 `vncPage` 返回的 HTML | Cookie `idcsmart_jwt` + URL token 参数 |
| 三方支付 | `pay` 返回 `data.html` | JS 拦截 `alipays://` / `weixin://` 用 Intent 唤起，返回后轮询 `pay/:id/status` |
| 富文本 | 帮助/公告 Html | Cookie 注入 |

统一封装 `WebViewActivity`：注入 Cookie（导航前）、拦截 scheme、下载/外链交给系统浏览器、返回键处理 WebView 历史。

## 6. 页面地图

```
启动/闪屏 → 登录/注册/找回密码（含二次验证）
底部导航：首页 | 产品 | 订单 | 工单 | 我的
首页：公告轮播、提醒卡（待支付/到期/工单）、产品卡片、快捷入口（充值/续费/API 密钥/帮助）
商品：分组 tab → 列表 → 详情 → 配置选购 → 加入购物车/立即购买 → 结算 → 支付方式 → 支付中/结果
订单：列表（tab 全部/未支付/已支付）→ 详情（商品明细/金额/支付方式/交易记录/删除/变更支付方式/凭证上传）
产品：列表（按分组/状态）→ 详情（概览/监控/管理 tab）
云主机管理：电源、重装（选镜像）、重置密码、救援、VNC、IP、流量、日志、升降级
独立服务器管理：电源、重装、重置密码、救援、VNC、IP、流量、防御、日志
工单：类型选择 → 新建（主题/类型/内容/附件）→ 列表 → 详情（会话/回复/附件/关闭）
我的：资料、安全（改密/手机/邮箱/操作密码）、余额（记录/冻结）、流量预警、API 密钥、帮助/公告、设置、退出
```

## 7. 关键流程

### 7.1 下单支付（相位 1 验收：余额）

1. 商品配置 → 结算（`cart/settle` 或 `product/settle`）→ 订单确认页展示金额。
2. 支付方式：`gateway` + 余额（`credit`）。
3. 余额支付：`POST pay {id, gateway:"credit"}` → `code=Paid` 即完成；余额不足则提示充值/换方式。
4. 三方支付：`data.html` → WebView → scheme 唤起 → 回 App 轮询 `pay/:id/status`，`Paid` 停止；超时给"稍后自动更新"。
5. 充值：`POST recharge {amount, gateway}` 同链路。

### 7.2 产品操作（云主机）

详情页拉 `mf_cloud/:id`；操作前操作密码校验；操作后轮询 `status`；VNC 加载模块页；监控用 `chart`/`real_data`；重装需选镜像并二次确认。

### 7.3 工单

列表/详情来自插件路由；附件用 `POST /console/v1/upload`；回复后刷新会话。

## 8. 错误处理与边界

- 服务端统一 `status`：200/400/401/403；`msg` 直接展示（中文），特殊 code（如 `Paid`/`Unpaid`）按业务解释。
- 401：清登录态 → 登录页，保留目标路由（返回后跳回）。
- 重复提交拦截（RejectRepeatRequest）：提示"请勿重复操作"，按钮进入 loading 禁用。
- 网络：超时 15s，GET 重试 1 次；支付轮询 2s×60 次上限。
- 金额、时间格式化统一工具；时区按服务器返回原样展示。
- 空态、无权限、维护模式（401 + 维护词条）友好展示。

## 9. 测试与验收

- 单测：AES 加密与登录参数、ApiResponse 解析、金额格式化、购物车合并、支付轮询状态机（MockWebServer）。
- Compose UI 测试：登录、结算支付（余额）、工单回复三条主链路（对 MockServer）。
- 真机回归（必须）：`http://192.168.3.29/` + `buyer@test.com`，流程：登录 → 浏览商品 → 下单 → 余额支付 → 开通 → 电源/重装/VNC → 工单往返 → 改密 → 退出重登。
- Phase 1 验收清单：
  1. 密码/验证码登录、图形码、二次验证；
  2. 商品配置与价格正确；
  3. 余额支付订单状态变为已支付、产品开通；
  4. 云主机/独立服务器电源与 VNC 可用；
  5. 工单创建-回复-关闭；
  6. 账户改密、换绑、余额记录；
  7. 无明文 JWT 日志、无崩溃（firebase crashlytics 不接，用本地 logcat 检查）。

## 10. 构建与发布

- 目录：`F:\my\idc.mian\idcsmart-app`（独立 git 仓库，Apache-2.0）。
- 工具链：安装 `cmdline-tools`、`platform-tools`、`build-tools;35.0.0`、`platforms;android-35`；Gradle Wrapper 命令行构建。
- 命令：`./gradlew assembleRelease`；签名 keystore 生成于本地（不入库），README 说明。
- 版本：`versionCode` 递增，Tag `vX.Y.Z`；每阶段 Release 附 APK 与回归清单。
- 开源合规：LICENSE=Apache-2.0；NOTICE 列第三方组件（Compose/Retrofit/OkHttp/Coil/Vico/Hilt）；不提交 keystore、`local.properties`、真实站点凭据。

## 11. 风险与开放问题

| 风险 | 应对 |
|---|---|
| VNC 是 Web 画布，非纯原生 | 统一 WebView 承载，属既定例外 |
| 站点换模块（非 mf_cloud/mf_dcim） | 原生页不通用；README 声明，后续按需扩展 |
| HTTP 明文 | 默认允许但文档警告；建议 HTTPS |
| 服务端登录 IP 校验开启时换网需重登 | App 遇到 401 统一跳登录，不特殊处理 |
| 工单等插件路由随插件版本变化 | 以当前 4.x 接口为准，接口变化进 Phase 2 兼容 |
| 开源后被滥用/白标 | Apache-2.0 允许商用；不提供官方支持承诺 |
| 无推送，客户感知弱 | 首页提醒 + 工单/订单角标；Phase 3 可选 |

- 开放问题：正式发布时的 App 名称与默认站点地址（当前用占位"客户中心"、`http://localhost/`）。