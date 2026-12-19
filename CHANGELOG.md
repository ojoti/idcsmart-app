# 更新日志

本项目的显著变更都记录在此文件。格式参考 [Keep a Changelog](https://keepachangelog.com/zh-CN/1.1.0/)，版本号遵循
[语义化版本](https://semver.org/lang/zh-CN/)。客户端版本号见 `app/build.gradle.kts` 的 `versionName`（当前 `0.1.0`）。

## [Unreleased]

### 计划中

- 推送通知（FCM / 厂商推送，复用深链跳转），详见 `docs/FORK_GUIDE.md`「可选推送」
- 桌面小组件（产品到期提醒 / 余额）

## [0.1.0] - 2026-12-19

首个公开版本：覆盖 IDCSMART V10 前台 `console/v1` 的 150 个强类型接口与 `remf_cloud` / `remf_dcim`
模块的 30+ 个动态接口，全部页面为原生 Jetpack Compose 实现。

### 认证与账户

- 登录（密码 AES-128-CBC 加密提交 / 验证码）、注册、找回密码、图形验证码
- 异地登录安全验证：操作密码 / 邮箱码 / 手机码 / 实名验证（WebView 打开验证页 + 状态轮询）
- 账户资料、修改密码、换绑手机 / 邮箱、操作密码
- 余额记录、充值记录、交易记录、冻结余额、流量预警、操作日志
- API 密钥（创建 / 白名单 / 删除）、SSH 密钥（`idcsmart_ssh_key`）

### 交易链路

- 商品分组 / 列表 / 搜索 / 详情、配置选购、实时价格计算、库存显示
- 商品自定义字段（文本 / 链接 / 密码 / 多行 / 下拉 / 勾选 / 说明）与自定义字段上传
- 优惠码：配置页实时预览抵扣、购物车单品优惠码应用 / 移除、产品详情专属优惠码
- 购物车：增删改数量、批量删除已选、清空、结算
- 支付：余额支付（`gateway=credit`）、支付宝 / 微信（WebView 承载 + `alipays://` `weixin://` 唤起）、银行转账凭证
- 订单：列表 / 详情 / 删除 / 批量删除 / 变更支付方式 / 交易记录 / 按需计费订单合并支付 / 支付结果轮询

### 产品与主机管理

- 我的产品列表（关键词 / 状态筛选）、产品详情、续费、升降级、备注
- 按需计费与包年包月互转、自动释放时间设置
- 云主机 / 独立服务器基础管理：开机、关机、重启、强制关机 / 重启、重装、重置密码、救援模式、VNC、监控数据
- 云主机高级管理：磁盘挂载 / 卸载 / 购买 / 扩容、快照与备份（创建 / 还原 / 删除 / 额度调整）、
  流量包、VPC 网络增删改与切换、NAT 转发 / 建站、附加 IP、防御升级、配置升级、套餐升降级、远程连接
- 独立服务器高级管理：常用配置升级（IP / 带宽 / 流量 / 防御 / 选配硬件）、按 IP 防御升级、
  远程连接、重装状态查询、重启 VNC
- 流量包（`idcsmart_flow_packet`）：我的流量包（按产品分组、有效 / 已过期）、选择产品购买
  （固定容量 / 自定义容量按量计费、有效期、月限购与库存提示）、未支付订单阈值触发图形验证码、免费流量包直接发放
- 自动续费开关（`idcsmart_renew`）
- 卡密充值（`idcsmart_card_recharge`）：余额充值页入口、卡号卡密兑换、卡密充值记录
- 自助停用 / 退款（`idcsmart_refund`）：到期停用 / 立即停用、金额预估、安全验证、取消申请
- 余额提现（`idcsmart_withdraw`）：按站点规则申请、手续费预估、提现记录

### 子账户与实名认证

- 子账户管理（`idcsmart_sub_account`）：创建 / 编辑 / 启用停用 / 删除，权限树、可见产品、通知设置
- 实名认证（`idcsmart_certification`）：个人 / 企业认证、自定义资料项与图片上传、付费认证订单、
  第三方验证页（WebView）与状态轮询

### 工单与内容

- 工单（`idcsmart_ticket`）：列表（关键词 / 状态 / 类型筛选）、新建（附件上传）、详情会话、回复、催办、关闭
- 公告、帮助中心（可搜索）、新闻动态（列表 + 富文本详情，支持上一篇 / 下一篇）
- 文件下载（按文件夹筛选，调用系统浏览器下载）、意见反馈、方案咨询、首页产品全局搜索

### 体验与安全

- **液态玻璃 UI**：按设备型号 / 内存 / 处理器自动分档（完整液态玻璃 / 标准玻璃 / 精简版），
  运行中平均帧时间超过 24ms 自动降档；可在「我的 → 界面效果」手动指定
- **底部悬浮胶囊导航**：选中透镜 550ms 弹性滑动，切换时 1.14 倍放大回落（220ms + 300ms），
  620ms 折射涟漪（16 条横带按行波相位水平错位，幅度 14dp 衰减）；标准档仅滑动；精简版回退 Material3 导航
- **应用锁**：指纹 / 面容（BiometricPrompt）优先，回退锁屏密码；退到后台再回来需解锁
- **深链**：`idcsmart://host|order|ticket|product/{id}` 与 `https://<deepLinkHost>/app/...`，
  未登录 / 锁定时先完成登录或解锁再直达目标页
- **平板 / 横屏适配**：屏幕宽度 ≥ 600dp 时切换为左侧 `NavigationRail`
- 支付图标按网关名称自动匹配（微信 / 支付宝 / 余额 / 银行 / 通用）

### 工程

- Kotlin 2.0 + Jetpack Compose（Material3）、Hilt、Retrofit + OkHttp + kotlinx.serialization、
  DataStore + Android Keystore（AES-GCM）加密存储 token
- JVM 单元测试 9 组（JUnit4 + MockWebServer + coroutines-test）
- 文档：`README.md`、`docs/ARCHITECTURE.md`、`docs/FORK_GUIDE.md`、`docs/API_COVERAGE.md`、
  设计稿 `docs/superpowers/specs/`、实施计划 `docs/superpowers/plans/`
- GitHub Actions CI（单元测试 + 调试包构建）与 Issue / PR 模板
