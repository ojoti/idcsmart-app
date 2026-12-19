# 接口覆盖清单

本文列出 App 实际调用的 IDCSMART V10 接口，便于对照服务端版本、排查插件依赖。所有路径均相对
`console/v1/`（`AppConfig.apiBase`），由 `AuthInterceptor` 统一附加 `Authorization: Bearer <token>`；
响应结构为 `{status, msg, data, code}`，`status == 0` 视为成功，否则抛出 `ApiException(status, msg)`。

- 强类型接口 **150** 个：分布在 `core/*/XxxApi.kt`，路径为 Retrofit 注解写死；
- 模块动态接口 **30+** 个：云主机 / 独立服务器模块（`remf_cloud` / `remf_dcim`）按产品实例拼接路径，
  经 `HostApi` 的 `getRaw / postRaw / putRaw / deleteRaw(@Url)` 调用；上游财务实例（`remf_finance`）仅支持
  基础开关机与部分接口。

> 标注「插件」的接口在服务端未安装 / 未启用对应插件时返回“未安装 / 未启用”类错误，App 识别为
> `PluginUnavailable` 并隐藏或提示入口，不影响其他功能。

## 认证与登录（`core/auth/AuthApi.kt`，11 个）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `common` | 公共配置（站点名、语言、货币等） |
| GET | `captcha` | 图形验证码 |
| GET | `/captcha/tp_captcha/index/refresh` | 刷新图形验证码 |
| POST | `login` | 登录（密码 AES-128-CBC + Base64 加密提交） |
| POST | `register` | 注册 |
| POST | `account/password_reset` | 找回密码 |
| POST | `phone/code` | 发送手机验证码 |
| POST | `email/code` | 发送邮件验证码 |
| POST | `logout` | 退出登录 |
| POST | `login/exception/certification/create` | 异地登录：创建实名验证 |
| GET | `login/exception/certification/status` | 异地登录：查询实名验证状态 |

## 账户中心（`core/account/AccountApi.kt`，22 个）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `account` | 账户资料 |
| PUT | `account` | 修改账户资料 |
| PUT | `account/phone/old` | 校验原手机号 |
| PUT | `account/phone` | 换绑手机号 |
| PUT | `account/email/old` | 校验原邮箱 |
| PUT | `account/email` | 换绑邮箱 |
| PUT | `account/password` | 修改密码 |
| PUT | `account/password/code` | 验证码方式重置密码 |
| PUT | `account/operate_password` | 设置 / 修改操作密码 |
| GET | `account/traffic_warning` | 流量预警设置 |
| PUT | `account/traffic_warning` | 保存流量预警设置 |
| GET | `account/credit/freeze` | 冻结余额明细 |
| POST | `account/credit/remind` | 余额不足提醒 |
| GET | `credit` | 余额记录 |
| GET | `transaction` | 交易记录 |
| GET | `log` | 操作日志 |
| GET | `api` | API 密钥列表 |
| POST | `api` | 创建 API 密钥 |
| PUT | `api/{id}/white_list` | 修改 API 密钥白名单 |
| DELETE | `api/{id}` | 删除 API 密钥 |
| GET | `country` | 国家 / 地区列表 |
| GET | `common` | 公共配置 |

## 商品与购物车（`core/commerce/CommerceApi.kt`）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `product/group/first` | 商品一级分组 |
| GET | `product/group/second` | 商品二级分组 |
| GET | `product` | 商品列表（分组 / 关键词 / 分页） |
| GET | `product/{id}` | 商品详情 |
| GET | `product/{id}/stock` | 商品库存 |
| POST | `product/{id}/config_option` | 配置选项价格计算 |
| GET | `product/{id}/self_defined_field/order_page` | 商品自定义字段 |
| GET | `product/{id}/remf_finance/order_page` | 上游财务实例订购页 |
| GET | `product/{id}/remf_finance/image` | 上游财务实例镜像列表 |
| POST | `promo_code/apply` | 优惠码预览 / 应用（插件 `promo_code`） |
| GET | `cart` | 购物车 |
| POST | `cart` | 加入购物车 |
| PUT | `cart/{position}` | 修改购物车项 |
| PUT | `cart/{position}/qty` | 修改购物车项数量 |
| DELETE | `cart/{position}` | 删除购物车项 |
| DELETE | `cart/batch` | 批量删除已选购物车项 |
| DELETE | `cart` | 清空购物车 |
| POST | `cart/settle` | 购物车结算（生成订单） |
| POST | `product/settle` | 商品直接结算（生成订单） |
| POST | `upload` | 上传附件（自定义字段图片等） |

## 支付与充值

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `gateway` | 已启用的支付网关列表 |
| POST | `pay` | 发起支付（余额 / 三方网关） |
| GET | `pay/{id}/status` | 查询支付结果（轮询） |
| POST | `credit` | 余额支付 |
| POST | `recharge` | 余额充值 |

## 订单

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `order` | 订单列表 |
| GET | `order/{id}` | 订单详情 |
| DELETE | `order/{id}` | 删除订单 |
| DELETE | `order` | 批量删除订单 |
| PUT | `order/{id}/gateway` | 变更支付方式 |
| GET | `order/{id}/transaction_record` | 订单交易记录 |
| POST | `order/{id}/submit_application` | 提交支付凭证（银行转账） |
| PUT | `order/{id}/voucher` | 上传支付凭证 |
| POST | `order/on_demand/combine` | 按需计费订单合并支付 |

## 首页与产品（`core/host/HostApi.kt`，24 个强类型接口）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `index` | 首页概览（会员信息、待办统计） |
| GET | `index/host` | 首页产品列表 |
| GET | `ticket/statistic` | 工单统计 |
| GET | `host` | 产品列表（关键词 / 状态 / 分页） |
| GET | `host/{id}` | 产品详情 |
| GET | `host/{id}/ip` | 产品 IP 列表 |
| GET | `host/{id}/specific_info` | 产品专项信息 |
| GET | `promo_code/host/{id}/promo_code` | 产品专属优惠码（插件 `promo_code`） |
| PUT | `host/{id}/notes` | 修改产品备注 |
| POST | `host/{id}/module/suspend` | 停用产品（插件 `idcsmart_refund`） |
| POST | `host/{id}/module/unsuspend` | 解除停用 |
| GET | `host/{id}/view` | 网页管理页地址 |
| PUT | `host/{id}/auto_release_time` | 设置自动释放时间 |
| GET | `host/{id}/on_demand_to_recurring_prepayment` | 按需转包年包月：可选周期与价格 |
| POST | `host/{id}/on_demand_to_recurring_prepayment` | 按需转包年包月：下单 |
| GET | `host/{id}/recurring_prepayment_to_on_demand` | 包年包月转按需：价格 |
| POST | `host/{id}/recurring_prepayment_to_on_demand` | 包年包月转按需：提交 |
| DELETE | `host/{id}/recurring_prepayment_to_on_demand` | 取消包年包月转按需 |
| GET | `host/{id}/renew` | 续费选项与价格 |
| POST | `host/{id}/renew` | 续费下单 |
| GET | `host/{id}/product_upgrade` | 可升级的产品列表 |
| GET | `host/{id}/product_upgrade/config` | 升级配置项 |
| POST | `host/{id}/product_upgrade/price` | 升级价格计算 |
| POST | `host/{id}/product_upgrade/order` | 升级下单 |

## 模块动态接口（`remf_cloud` / `remf_dcim`，`HostApi` 的 `*Raw(@Url)`）

路径前缀 `prefix` 由产品所属模块决定：`mf_cloud` → `remf_cloud`，`mf_dcim` → `remf_dcim`，
`mf_finance` / 上游财务 → `remf_finance`。`{base} = $prefix/$hostId`。

### 基础管理（`feature/host/HostManageViewModel.kt`）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `$prefix/$hostId/status` | 实例状态 |
| GET | `$prefix/$hostId/real_data` | 实时 CPU / 内存占用 |
| GET | `$prefix/$hostId/flow` | 流量使用情况 |
| GET | `$prefix/$hostId/ip` | 实例 IP 列表 |
| GET | `$prefix/$hostId/log?page=1&limit=20` | 操作日志 |
| GET | `product/$productId/remf_${cloud\|dcim}/image` | 可重装系统镜像 |
| POST | `$prefix/$hostId/on` / `off` / `reboot` / `hard_off` / `hard_reboot` | 开机 / 关机 / 重启 / 强制关机 / 强制重启 |
| POST | `$prefix/$hostId/vnc` | 获取 VNC 地址 |
| POST | `$prefix/$hostId/vnc/start` | 重启 VNC |
| POST | `$prefix/$hostId/reset_password` | 重置密码 |
| POST | `$prefix/$hostId/rescue` | 进入救援模式 |
| POST | `$prefix/$hostId/rescue/exit` | 退出救援模式（`remf_finance` 为 `exit_rescue`） |
| POST | `$prefix/$hostId/reinstall` | 重装系统 |

### 云主机高级管理（`feature/host/HostAdvancedViewModel.kt`，仅 `remf_cloud`）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `$prefix/$hostId` | 实例详情（线路、产品 ID 等） |
| GET | `product/$productId/remf_cloud/order_page` | 磁盘类型 / 快照与备份额度选项 |
| GET | `product/$productId/remf_cloud/line/$lineId` | 线路配置（CPU / 内存 / 带宽 / 流量等选项） |
| GET | `$base/disk` | 磁盘列表 |
| POST | `$base/disk/$diskId/mount` / `unmount` | 挂载 / 卸载磁盘 |
| POST | `$base/disk/price` / `$base/disk/order` | 购买磁盘：询价 / 下单 |
| POST | `$base/disk/resize` / `$base/disk/resize/order` | 扩容磁盘：询价 / 下单 |
| GET | `$base/snapshot?page=1&limit=50` | 快照列表 |
| POST | `$base/snapshot` | 创建快照 |
| POST | `$base/snapshot/restore` | 还原快照 |
| DELETE | `$base/snapshot/$snapshotId` | 删除快照 |
| GET | `$base/backup?page=1&limit=50` | 备份列表 |
| POST | `$base/backup` | 创建备份 |
| POST | `$base/backup/restore` | 还原备份 |
| DELETE | `$base/backup/$backupId` | 删除备份 |
| GET | `$base/backup_config?type=&num=` | 快照 / 备份额度调整询价 |
| POST | `$base/backup_config/order` | 快照 / 备份额度调整下单 |
| GET | `$base/traffic_package?page=1&limit=50` | 流量包列表（`idcsmart_flow_packet`） |
| GET | `$base/vpc_network?page=1&limit=50` | VPC 网络列表 |
| POST | `$base/vpc_network` | 创建 VPC 网络 |
| PUT | `$base/vpc_network/$id` | 重命名 VPC 网络 |
| DELETE | `$base/vpc_network/$id` | 删除 VPC 网络 |
| PUT | `$base/vpc_network` | 切换 VPC 网络（`vpc_network_id`） |
| POST | `$base/nat_acl` | 创建 NAT 转发（端口转发） |
| DELETE | `$base/nat_acl?nat_acl_id=$id` | 删除 NAT 转发 |
| POST | `$base/nat_web` | 创建 NAT 建站 |
| DELETE | `$base/nat_web?nat_web_id=$id` | 删除 NAT 建站 |
| GET | `$base/ip_num?ip_num=$num` | 附加 IP 询价 |
| POST | `$base/ip_num/order` | 附加 IP 下单 |
| GET | `$base/upgrade_defence/price?ip=&peak_defence=` | 防御升级询价 |
| POST | `$base/upgrade_defence/order` | 防御升级下单 |
| GET | `$base/common_config?...` | 配置升级询价（CPU / 内存 / 带宽 / 流量 / 防御） |
| POST | `$base/common_config/order` | 配置升级下单 |
| GET | `$base/recommend_config/price?recommend_config_id=$id` | 推荐配置询价 |
| POST | `$base/recommend_config/order` | 推荐配置下单 |
| POST | `$base/simulate_physical_machine` | 远程连接（模拟物理机运行） |

### 独立服务器高级管理（`remf_dcim`）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `$prefix/$hostId` | 实例详情（线路、产品 ID 等） |
| GET | `product/$productId/remf_dcim/line/$lineId` | 线路配置（IP / 带宽 / 流量 / 防御 / 选配硬件等） |
| GET | `$base/common_config?...` | 常用配置升级询价（公网 IP / 带宽 / 流量 / 防御 / 内存 / 硬盘 / 显卡） |
| POST | `$base/common_config/order` | 常用配置升级下单 |
| GET | `$base/upgrade_defence/price?ip=&peak_defence=` | 按 IP 防御升级询价 |
| POST | `$base/upgrade_defence/order` | 按 IP 防御升级下单 |
| GET | `$base/recommend_config/price?recommend_config_id=$id` | 推荐配置询价 |
| POST | `$base/recommend_config/order` | 推荐配置下单 |
| POST | `$base/simulate_physical_machine` | 远程连接 |
| GET | `$base/reinstall_status` | 系统重装状态查询 |

## 工单（`core/ticket/TicketApi.kt`，9 个，插件 `idcsmart_ticket`）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `ticket` | 工单列表（关键词 / 状态 / 类型 / 产品 / 分页） |
| GET | `ticket/type` | 工单类型 |
| GET | `ticket/status` | 工单状态 |
| GET | `ticket/{id}` | 工单详情与会话 |
| POST | `ticket` | 新建工单 |
| POST | `ticket/{id}/reply` | 回复工单 |
| PUT | `ticket/{id}/close` | 关闭工单 |
| PUT | `ticket/{id}/urge` | 催办工单 |
| POST | `upload` | 上传工单附件 |

## 内容（`core/content/ContentApi.kt`，7 个）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `announcement/index` | 公告列表（插件 `idcsmart_announcement`） |
| GET | `announcement/{id}` | 公告详情 |
| GET | `help/index` | 帮助中心首页（插件 `idcsmart_help`） |
| GET | `help` | 帮助文档搜索 / 列表 |
| GET | `help/{id}` | 帮助文档详情 |
| GET | `news` | 新闻动态列表（插件 `idcsmart_news`） |
| GET | `news/{id}` | 新闻详情 |

## 插件能力（`core/plugin/PluginApi.kt`，43 个）

### 常用工具

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `ssh_key` | SSH 密钥列表（`idcsmart_ssh_key`） |
| POST | `ssh_key` | 添加 SSH 密钥 |
| PUT | `ssh_key/{id}` | 编辑 SSH 密钥 |
| DELETE | `ssh_key/{id}` | 删除 SSH 密钥 |
| GET | `file/folder` | 下载文件分类（`idcsmart_file_download`） |
| GET | `file` | 文件列表 |
| GET | `file/{id}/download` | 获取文件下载地址 |
| GET | `global_search` | 全局搜索（按主机名 / 产品名 / ID） |
| POST | `feedback` | 意见反馈 |
| POST | `consult` | 方案咨询 |
| GET | `auth` | 已启用认证接口插件（实名认证用） |
| GET | `module` | 模块列表 |
| POST | `upload` | 上传附件 |

### 自助停用 / 退款（`idcsmart_refund`）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `refund/host/{id}/refund` | 产品退款信息（可退金额预估、是否可退） |
| GET | `refund` | 退款记录（按产品筛选） |
| POST | `refund` | 提交停用 / 退款申请 |
| PUT | `refund/{id}/cancel` | 取消退款申请 |

### 余额提现（`idcsmart_withdraw`）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `withdraw/rule/credit` | 提现规则（最低金额、手续费） |
| GET | `withdraw` | 提现记录 |
| POST | `withdraw` | 提交提现申请 |

### 子账户（`idcsmart_sub_account`）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `sub_account` | 子账户列表 |
| GET | `sub_account/{id}` | 子账户详情（权限、可见产品） |
| POST | `sub_account` | 创建子账户 |
| PUT | `sub_account/{id}` | 编辑子账户 |
| DELETE | `sub_account/{id}` | 删除子账户 |
| PUT | `sub_account/{id}/status` | 启用 / 停用子账户 |

### 实名认证（`idcsmart_certification`）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `certification/info` | 实名认证信息（个人 / 企业） |
| GET | `certification/plugin` | 可用认证接口插件 |
| GET | `certification/custom_fields` | 自定义资料项 |
| POST | `certification/person` | 提交个人认证 |
| POST | `certification/company` | 提交企业认证 |
| GET | `certification/plugin/config` | 认证接口参数配置 |
| POST | `certification/plugin/order` | 付费认证下单 |
| GET | `certification/auth` | 第三方验证页地址 |
| GET | `certification/status` | 认证状态（轮询） |

### 流量包（`idcsmart_flow_packet`）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `flow_packet/host` | 可购买流量包的产品 |
| GET | `flow_packet/mine_grouped` | 我的流量包（按产品分组） |
| GET | `flow_packet/captcha_status` | 是否需要图形验证码 |
| GET | `host/{id}/flow_packet` | 产品可购流量包列表 |
| POST | `host/{id}/flow_packet_order` | 流量包下单 |

### 卡密充值（`idcsmart_card_recharge`）

| 方法 | 路径 | 说明 |
|---|---|---|
| GET | `card_recharge/config` | 卡密充值开关与说明 |
| GET | `card_recharge/records` | 卡密充值记录 |
| POST | `card_recharge/redeem` | 卡号卡密兑换 |

## 服务端返回但未在 App 中调用的能力

以下能力属于 IDCSMART 官方接口但移动端场景不适用或未纳入当前范围（如有需要可按
`docs/ARCHITECTURE.md` 的“二次开发指引”扩展）：

- 三方登录（OAuth 回跳依赖浏览器回调）；
- 部分上游 / 代理商专属接口（`remf_finance` 仅使用订购页与镜像两个接口）；
- 需要网页表单的支付网关（App 在 `WebViewActivity` 中直接承载服务端返回的支付表单，不解析其内部接口）。
