# 参与贡献

感谢你愿意改进这个项目！无论是修 Bug、加功能、改文档还是补充测试，都欢迎提交 Issue 与 Pull Request。

## 开发环境

| 依赖 | 版本 |
|---|---|
| JDK | 17 |
| Android SDK | Platform 35、Build-Tools 35.0.0 |
| Gradle | 8.11.1（随 `./gradlew` 自动下载） |
| Android Studio | 可选（Ladybug 及以上可直接打开仓库） |

命令行构建只需要 `ANDROID_HOME`（或 `local.properties` 中的 `sdk.dir`），详见 README 的「快速开始」。

```bash
./gradlew :app:testDebugUnitTest :app:assembleDebug   # 单元测试 + 调试包
./gradlew :app:assembleRelease                        # 发布包（需配置签名，见 docs/FORK_GUIDE.md）
```

> Windows 下如遇脚本换行问题，可在 Git Bash 中执行；`local.properties` 里的 `sdk.dir` 注意转义反斜杠
> （`sdk.dir=F\:\\android-sdk`）。

依赖仓库默认优先阿里云镜像（国内网络更快）；检测到 `CI=true` 环境变量时只使用 Google / Maven Central /
Gradle Plugin Portal 官方仓库。海外网络可加 `-PuseAliyunMirrors=false` 关闭镜像，国内环境设置了 `CI=true`
时可加 `-PuseAliyunMirrors=true` 强制走镜像。

## 提 Issue

- **Bug**：请使用 Bug 报告模板，尽量附上：设备型号与 Android 版本、App 版本（或 commit）、服务端 IDCSMART
  版本与已安装插件、复现步骤、期望结果与实际结果、相关日志（**务必脱敏**：隐藏域名、token、Cookie、账号信息）。
- **新功能 / 插件适配**：请使用功能建议模板，说明使用场景与对应的服务端接口（如有）。
- 提交前先搜索是否已有相同 Issue。

## 提 Pull Request

1. Fork 仓库并基于 `master` 新建分支，分支名建议 `feat/xxx`、`fix/xxx`、`docs/xxx`。
2. 保持单个 PR 聚焦一件事，避免夹带无关重构。
3. 提交信息沿用仓库风格（类型 + 中文摘要），例如：
   - `feat: 底部导航改为纯白悬浮胶囊，切换时透镜弹性滑动并带折射涟漪`
   - `fix: 工单附件上传失败时未提示错误`
   - `docs: 补充流量包接口说明`
4. 提交前确认 `./gradlew :app:testDebugUnitTest :app:assembleDebug` 通过。
5. UI 改动请在 PR 描述中附上截图（完整液态玻璃 / 标准玻璃 / 精简版三档中受影响的档位），
   并说明是否在真机或模拟器上验证过。
6. 涉及网络接口的改动，请对照 `docs/API_COVERAGE.md` 更新对应条目。

## 代码约定

- **分层**：`feature/<模块>/XxxScreen.kt`（Compose）+ `XxxViewModel.kt`（StateFlow）；
  接口放 `core/<域>/XxxApi.kt` + `XxxModels.kt`，经 `XxxRepository.kt` 暴露给 ViewModel。
  不要在 Composable 里直接创建 Retrofit 或发起请求。
- **依赖注入**：构造注入 + `@Singleton`，不手写 Hilt Module（见 `docs/ARCHITECTURE.md`）。
- **插件接口**：统一走 `core/plugin/PluginRepository.kt`，未安装 / 未启用识别为 `PluginUnavailable`，
  入口按需隐藏或提示“暂不可用”，不得影响核心下单 / 支付流程。
- **界面**
  - 卡片统一 `import com.mianyupro.client.core.ui.glass.Card`，精简版会自动回退 Material3 原生卡片。
  - 视觉基调：纯白背景、玻璃本体透明（仅边缘高光与柔和投影），不做色散与彩色背景。
  - 界面文案目前为中文硬编码在 Composable 中（`strings.xml` 仅 `app_name`），新增文案沿用中文。
  - 新增图标优先用 Material Icons（`material-icons-extended`）或 `res/drawable/gateway_*.xml` 风格的矢量图。
- **网络**：新增接口在 `XxxApi.kt` 加 Retrofit 方法，模型使用 `@Serializable` 并为新字段提供默认值，
  以兼容服务端增删字段（Json 已开启 `ignoreUnknownKeys / explicitNulls=false / coerceInputValues`）。
- **日志**：禁止在日志中输出 token、密码、Cookie、完整响应体等敏感信息。
- **测试**：纯逻辑（解析、加密、分档、深链、URL 处理）请补充 JVM 单测，放在 `app/src/test/`（JUnit4）。
- **注释**：默认不写注释，只在“为什么”不明显时写一行简短说明。

## 不要提交的内容

- 签名文件 `keystore/`、`keystore.properties`、`local.properties`
- 真实站点的域名凭据、账号、token、Cookie、抓包内容、未脱敏截图
- `google-services.json`、厂商推送密钥等由 Fork 者自行申请的文件
- 构建产物与本地日志（`build/`、`.gradle/`、`build.log` 已在 `.gitignore` 中忽略）

## 文档索引

- `docs/ARCHITECTURE.md`：分层、启动流程、导航、网络层、液态玻璃、WebView 边界、测试
- `docs/FORK_GUIDE.md`：Fork 成自己 App 的全部改动点（配置、品牌、深链、推送、玻璃参数、构建签名）
- `docs/API_COVERAGE.md`：已覆盖的 `console/v1` 接口与模块动态接口清单
- `docs/superpowers/specs/`、`docs/superpowers/plans/`：设计文档与 Phase 1 实施计划

## 行为准则

请保持友善与尊重，就事论事地讨论技术问题；不欢迎人身攻击、骚扰或带有歧视性的言论。
