# Phase 1A · 工程基座与认证壳层 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在 `F:\my\idc.mian\idcsmart-app` 从零搭出可构建、可登录、可滚动的 IDCSMART V10 客户中心安卓 App 基座（Kotlin + Compose），并具备 Fork 配置、JWT 会话、WebView 桥接与开源文档。

**Architecture:** 单 Activity + Navigation-Compose，MVVM + Hilt + Retrofit；配置来自 `assets/app_config.json`（Debug 可运行时覆盖 base URL）；登录密码 AES-128-CBC 加密后提交 `console/v1/login`，JWT 经 Android Keystore 加密存 DataStore，OkHttp 拦截器注入 `Authorization: Bearer`；401 统一登出。

**Tech Stack:** Kotlin 2.0.21 / Compose BOM 2024.12.01 / AGP 8.7.3 / Gradle 8.11.1 / JDK 17 / Hilt 2.52 / Retrofit 2.11 / OkHttp 4.12 / kotlinx-serialization 1.7.3 / Coil 2.7 / DataStore 1.1.1。

**Spec:** `docs/superpowers/specs/2026-12-19-idcsmart-android-app-design.md`

## Global Constraints

- 包名/namespace：`com.mianyupro.client`；minSdk 26，compileSdk/targetSdk 35。
- API 基址：`{{base_url}}console/v1`（base_url 必须以 `/` 结尾）。
- 登录密码：AES-128-CBC/PKCS5 + Base64；默认 key `idcsmart.finance`、iv `9311019310287172`。
- 鉴权头：`Authorization: Bearer <jwt>`；H5 用 Cookie `idcsmart_jwt`。
- 测试站：`http://localhost/`；真机联调 `http://192.168.3.29/`；测试账号 `buyer@test.com` / `buyer@test.com`。
- 支付：余额 `gateway=credit`。
- 不提交 keystore、local.properties、任何真实凭据；License=Apache-2.0。
- 每次提交前测试必须绿；遵循 TDD（先失败测试，再最小实现）。

---

### Task 1: Android 工具链与工程脚手架

**Files:**
- Create: `settings.gradle.kts`, `build.gradle.kts`, `gradle.properties`, `gradle/wrapper/gradle-wrapper.properties`, `gradlew`, `gradlew.bat`（由 `gradle wrapper` 生成）
- Create: `app/build.gradle.kts`, `app/src/main/AndroidManifest.xml`, `app/proguard-rules.pro`
- Create: `app/src/main/java/com/mianyupro/client/App.kt`, `MainActivity.kt`
- Create: `app/src/main/res/values/themes.xml`, `strings.xml`, `colors.xml`
- Create: `local.properties`（本机 only，需 .gitignore）

**Interfaces:**
- Produces: 可执行 `./gradlew :app:assembleDebug` 的工程；`App`（@HiltAndroidApp）、`MainActivity`（Compose 入口）。

- [ ] **Step 1: 安装 SDK 工具链（用户已授权）**

```bash
mkdir -p /f/my/idc.mian/android-sdk/cmdline-tools
curl -L -o /tmp/cmdtools.zip https://dl.google.com/android/repository/commandlinetools-win-11076708_latest.zip
unzip -q /tmp/cmdtools.zip -d /tmp/cmdtools
mv /tmp/cmdtools/cmdline-tools /f/my/idc.mian/android-sdk/cmdline-tools/latest
export ANDROID_HOME="F:\\my\\idc.mian\\android-sdk"
yes | /f/my/idc.mian/android-sdk/cmdline-tools/latest/bin/sdkmanager.bat --sdk_root="$ANDROID_HOME" --licenses
/f/my/idc.mian/android-sdk/cmdline-tools/latest/bin/sdkmanager.bat --sdk_root="$ANDROID_HOME" "platform-tools" "platforms;android-35" "build-tools;35.0.0"
```

Expected: `adb --version` 可运行，`platforms/android-35` 存在。

- [ ] **Step 2: 写入 Gradle 工程文件**

`settings.gradle.kts`:

```kotlin
pluginManagement {
    repositories {
        google()
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/gradle-plugin")
        maven("https://maven.aliyun.com/repository/public")
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        google()
        maven("https://maven.aliyun.com/repository/google")
        maven("https://maven.aliyun.com/repository/public")
        mavenCentral()
    }
}
rootProject.name = "idcsmart-client"
include(":app")
```

根 `build.gradle.kts`:

```kotlin
plugins {
    id("com.android.application") version "8.7.3" apply false
    id("org.jetbrains.kotlin.android") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.compose") version "2.0.21" apply false
    id("org.jetbrains.kotlin.plugin.serialization") version "2.0.21" apply false
    id("com.google.devtools.ksp") version "2.0.21-1.0.28" apply false
    id("com.google.dagger.hilt.android") version "2.52" apply false
}
```

`gradle.properties`:

```properties
org.gradle.jvmargs=-Xmx2g -Dfile.encoding=UTF-8
android.useAndroidX=true
kotlin.code.style=official
```

`app/build.gradle.kts`:

```kotlin
plugins {
    id("com.android.application")
    id("org.jetbrains.kotlin.android")
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.kotlin.plugin.serialization")
    id("com.google.devtools.ksp")
    id("com.google.dagger.hilt.android")
}

android {
    namespace = "com.mianyupro.client"
    compileSdk = 35
    defaultConfig {
        applicationId = "com.mianyupro.client"
        minSdk = 26
        targetSdk = 35
        versionCode = 1
        versionName = "0.1.0"
        testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"
    }
    buildTypes {
        release {
            isMinifyEnabled = false
            proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
        }
    }
    compileOptions {
        sourceCompatibility = JavaVersion.VERSION_17
        targetCompatibility = JavaVersion.VERSION_17
    }
    kotlinOptions { jvmTarget = "17" }
    buildFeatures { compose = true; buildConfig = true }
}

dependencies {
    val composeBom = platform("androidx.compose:compose-bom:2024.12.01")
    implementation(composeBom)
    implementation("androidx.compose.ui:ui")
    implementation("androidx.compose.ui:ui-tooling-preview")
    implementation("androidx.compose.material3:material3")
    implementation("androidx.compose.material:material-icons-extended")
    implementation("androidx.activity:activity-compose:1.9.3")
    implementation("androidx.lifecycle:lifecycle-runtime-compose:2.8.7")
    implementation("androidx.lifecycle:lifecycle-viewmodel-compose:2.8.7")
    implementation("androidx.navigation:navigation-compose:2.8.5")
    implementation("androidx.datastore:datastore-preferences:1.1.1")
    implementation("com.google.dagger:hilt-android:2.52")
    ksp("com.google.dagger:hilt-android-compiler:2.52")
    implementation("androidx.hilt:hilt-navigation-compose:1.2.0")
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("com.squareup.okhttp3:logging-interceptor:4.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.7.3")
    implementation("com.jakewharton.retrofit:retrofit2-kotlinx-serialization-converter:1.0.0")
    implementation("io.coil-kt:coil-compose:2.7.0")
    debugImplementation("androidx.compose.ui:ui-tooling")
    testImplementation("junit:junit:4.13.2")
    testImplementation("com.squareup.okhttp3:mockwebserver:4.12.0")
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.9.0")
    androidTestImplementation("androidx.test.ext:junit:1.2.1")
    androidTestImplementation("androidx.compose.ui:ui-test-junit4")
}
```

`local.properties`（不入库）：

```properties
sdk.dir=F\:\\my\\idc.mian\\android-sdk
```

- [ ] **Step 3: Manifest、Application、MainActivity、占位主题**

`app/src/main/AndroidManifest.xml`:

```xml
<manifest xmlns:android="http://schemas.android.com/apk/res/android">
    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.ACCESS_NETWORK_STATE" />
    <application
        android:name=".App"
        android:allowBackup="false"
        android:icon="@drawable/ic_logo_placeholder"
        android:label="@string/app_name"
        android:networkSecurityConfig="@xml/network_security_config"
        android:supportsRtl="true"
        android:theme="@style/Theme.IdcClient">
        <activity android:name=".MainActivity" android:exported="true">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
        <activity android:name=".core.web.WebViewActivity" android:exported="false" />
    </application>
</manifest>
```

`App.kt`:

```kotlin
package com.mianyupro.client

import android.app.Application
import dagger.hilt.android.HiltAndroidApp

@HiltAndroidApp
class App : Application()
```

`MainActivity.kt`（占位，后续任务替换内容）：

```kotlin
package com.mianyupro.client

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import dagger.hilt.android.AndroidEntryPoint

@AndroidEntryPoint
class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme {
                Surface { Text("IDCSMART Client") }
            }
        }
    }
}
```

资源：`res/values/strings.xml`（`app_name=客户中心`）、`res/values/colors.xml`、`res/values/themes.xml`（`Theme.IdcClient` 继承 `android:Theme.Material.Light.NoActionBar`）、`res/xml/network_security_config.xml`（`base-config cleartextTrafficPermitted="true"`）、`res/drawable/ic_logo_placeholder.xml`（简单云朵矢量）。

- [ ] **Step 4: 构建验证**

```bash
cd /f/my/idc.mian/idcsmart-app
export ANDROID_HOME="F:\\my\\idc.mian\\android-sdk"
./gradlew :app:assembleDebug --no-daemon
```

Expected: `BUILD SUCCESSFUL`，产物 `app/build/outputs/apk/debug/app-debug.apk`。

- [ ] **Step 5: 提交**

```bash
git add settings.gradle.kts build.gradle.kts gradle.properties gradlew gradlew.bat gradle app .gitignore
git commit -m "chore: Android 工程基座与构建链路"
```

### Task 2: 配置加载与品牌资源（Fork 友好）

**Files:**
- Create: `app/src/main/assets/app_config.json`
- Create: `app/src/main/java/com/mianyupro/client/core/config/AppConfig.kt`
- Create: `app/src/main/java/com/mianyupro/client/core/config/ConfigRepository.kt`
- Test: `app/src/test/java/com/mianyupro/client/core/config/AppConfigTest.kt`

**Interfaces:**
- Produces: `AppConfig(baseUrl, siteName, aesKey, aesIv, allowCleartext)`；`ConfigRepository.get(): AppConfig`、`suspend fun overrideBaseUrl(url: String)`、`fun baseUrlSync(): String`。

- [ ] **Step 1: 失败测试**

```kotlin
class AppConfigTest {
    @Test fun `normalizes base url to trailing slash`() {
        val cfg = AppConfig.parse("""{"base_url":"http://localhost","site_name":"客户中心",
            "aes_key":"idcsmart.finance","aes_iv":"9311019310287172","allow_cleartext":true}""")
        assertEquals("http://localhost/", cfg.baseUrl)
    }
    @Test fun `keeps explicit path base`() {
        val cfg = AppConfig.parse("""{"base_url":"http://x.com/idc/","site_name":"s",
            "aes_key":"k","aes_iv":"i","allow_cleartext":false}""")
        assertEquals("http://x.com/idc/", cfg.baseUrl)
    }
}
```

- [ ] **Step 2: 运行确认失败**：`./gradlew :app:testDebugUnitTest --tests "*AppConfigTest*"` → 编译失败（AppConfig 不存在）。

- [ ] **Step 3: 实现**

`AppConfig.kt`：

```kotlin
package com.mianyupro.client.core.config

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json

@Serializable
data class AppConfig(
    @SerialName("base_url") val baseUrl: String = "http://localhost/",
    @SerialName("site_name") val siteName: String = "客户中心",
    @SerialName("aes_key") val aesKey: String = "idcsmart.finance",
    @SerialName("aes_iv") val aesIv: String = "9311019310287172",
    @SerialName("allow_cleartext") val allowCleartext: Boolean = true,
) {
    val apiBase: String get() = baseUrl.trimEnd('/') + "/console/v1/"
    companion object {
        private val json = Json { ignoreUnknownKeys = true }
        fun parse(text: String): AppConfig =
            json.decodeFromString<AppConfig>(text).let {
                it.copy(baseUrl = it.baseUrl.trimEnd('/') + "/")
            }
    }
}
```

`ConfigRepository.kt`（Hilt @Singleton；读 assets，再读 DataStore 覆盖；内存缓存）：

```kotlin
@Singleton
class ConfigRepository @Inject constructor(
    @ApplicationContext private val context: Context,
) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    @Volatile private var cached: AppConfig? = null
    private val overrideKey = stringPreferencesKey("base_url_override")

    fun get(): AppConfig = cached ?: loadFromAssets().also { cached = it }
    fun baseUrlSync(): String = get().baseUrl

    fun overrideBaseUrl(url: String) {
        val normalized = url.trimEnd('/') + "/"
        cached = get().copy(baseUrl = normalized)
        scope.launch { context.appDataStore.edit { it[overrideKey] = normalized } }
    }
    private fun loadFromAssets(): AppConfig {
        val text = context.assets.open("app_config.json").bufferedReader().use { it.readText() }
        return AppConfig.parse(text)
    }
    suspend fun applyStoredOverride() {
        context.appDataStore.data.first()[overrideKey]?.let { url ->
            cached = get().copy(baseUrl = url.trimEnd('/') + "/")
        }
    }
}
```

（`appDataStore` 在 `core/config/DataStore.kt`：`val Context.appDataStore by preferencesDataStore("app_config")`。）

- [ ] **Step 4: 测试通过**：`./gradlew :app:testDebugUnitTest --tests "*AppConfigTest*"` → PASS。

- [ ] **Step 5: 提交**：`git add -A && git commit -m "feat(config): 站点与品牌配置加载、Debug 地址覆盖"`

### Task 3: 网络核心（Retrofit + JWT 拦截器 + 错误映射）

**Files:**
- Create: `core/network/ApiResponse.kt`, `ApiException.kt`, `AuthInterceptor.kt`, `ApiClient.kt`, `SessionEvents.kt`
- Create: `core/auth/TokenStore.kt`（接口 `TokenProvider`）
- Test: `app/src/test/java/com/mianyupro/client/core/network/ApiClientTest.kt`

**Interfaces:**
- Produces: `ApiResponse<T>(status,msg,data,code)`；`ApiException(status,msg,body)`；`ApiClient.create(apiBase, tokenProvider, sessionEvents): Retrofit`；`AuthInterceptor(provider)`；`SessionEvents.unauthorized: SharedFlow<Unit>`。

- [ ] **Step 1: 失败测试（MockWebServer 验证 Bearer 注入与错误映射）**

```kotlin
class ApiClientTest {
    @Test fun `injects bearer token`() = runTest {
        val server = MockWebServer().apply { start() }
        val retrofit = ApiClient.create(
            baseUrl = server.url("/console/v1/").toString(),
            tokenProvider = { "abc" },
            sessionEvents = SessionEvents(),
        )
        server.enqueue(MockResponse().setBody("""{"status":200,"msg":"ok","data":{"x":1}}"""))
        val resp = retrofit.create(TestApi::class.java).ping()
        val req = server.takeRequest()
        assertEquals("Bearer abc", req.getHeader("Authorization"))
        assertEquals(200, resp.status)
        server.shutdown()
    }
    interface TestApi {
        @GET("ping") suspend fun ping(): ApiResponse<JsonObject>
    }
}
```

- [ ] **Step 2: 运行确认失败**：`./gradlew :app:testDebugUnitTest --tests "*ApiClientTest*"`。

- [ ] **Step 3: 实现**

`ApiResponse.kt`：

```kotlin
@Serializable
data class ApiResponse<T>(
    val status: Int = 0,
    val msg: String = "",
    val data: T? = null,
    val code: String? = null,
)
```

`ApiException.kt`：`class ApiException(val status: Int, override val message: String, val body: ApiResponse<*>? = null) : Exception(message)`

`AuthInterceptor.kt`：

```kotlin
class AuthInterceptor(private val provider: () -> String?) : Interceptor {
    override fun intercept(chain: Interceptor.Chain): Response {
        val token = provider()
        val request = if (token.isNullOrBlank()) chain.request()
        else chain.request().newBuilder().header("Authorization", "Bearer $token").build()
        return chain.proceed(request)
    }
}
```

`SessionEvents.kt`：

```kotlin
@Singleton
class SessionEvents @Inject constructor() {
    private val _unauthorized = MutableSharedFlow<Unit>(extraBufferCapacity = 1)
    val unauthorized: SharedFlow<Unit> = _unauthorized
    fun notifyUnauthorized() { _unauthorized.tryEmit(Unit) }
}
```

`ApiClient.kt`：

```kotlin
object ApiClient {
    fun create(
        baseUrl: String,
        tokenProvider: () -> String?,
        sessionEvents: SessionEvents,
    ): Retrofit {
        val json = Json { ignoreUnknownKeys = true; explicitNulls = false }
        val client = OkHttpClient.Builder()
            .connectTimeout(15, TimeUnit.SECONDS)
            .readTimeout(20, TimeUnit.SECONDS)
            .addInterceptor(AuthInterceptor(tokenProvider))
            .addInterceptor { chain ->
                val resp = chain.proceed(chain.request())
                if (resp.code == 401) sessionEvents.notifyUnauthorized()
                resp
            }
            .build()
        return Retrofit.Builder()
            .baseUrl(baseUrl)
            .client(client)
            .addConverterFactory(json.asConverterFactory("application/json".toMediaType()))
            .build()
    }
}
```

- [ ] **Step 4: 测试通过**。

- [ ] **Step 5: 提交**：`git add -A && git commit -m "feat(network): ApiResponse、JWT 拦截器、401 事件"`

### Task 4: 密码加密与会话存储

**Files:**
- Create: `core/auth/AesPasswordCipher.kt`, `core/auth/SecretBox.kt`（接口 + Android Keystore 实现 + JVM 测试实现）, `core/auth/TokenStore.kt`
- Test: `app/src/test/java/com/mianyupro/client/core/auth/AesPasswordCipherTest.kt`, `TokenStoreTest.kt`

**Interfaces:**
- Produces: `AesPasswordCipher.encrypt(plain,key,iv): String`；`interface SecretBox { fun seal(String): String; fun open(String): String? }`；`TokenStore.tokenFlow: StateFlow<String?>`、`fun token(): String?`、`fun save(jwt)`、`fun clear()`。

- [ ] **Step 1: 失败测试（服务器实测向量）**

```kotlin
class AesPasswordCipherTest {
    @Test fun `matches server aes vector`() {
        assertEquals("HP/j1aJhw+GoD5XkYgGejQ==",
            AesPasswordCipher.encrypt("buyer@test.com", "idcsmart.finance", "9311019310287172"))
    }
    @Test fun `rejects bad key length`() {
        assertThrows(IllegalArgumentException::class.java) {
            AesPasswordCipher.encrypt("x", "short", "9311019310287172")
        }
    }
}
```

- [ ] **Step 2: 确认失败**。

- [ ] **Step 3: 实现**

`AesPasswordCipher.kt`：

```kotlin
object AesPasswordCipher {
    fun encrypt(plain: String, key: String, iv: String): String {
        val keyBytes = key.toByteArray(Charsets.UTF_8)
        val ivBytes = iv.toByteArray(Charsets.UTF_8)
        require(keyBytes.size == 16) { "AES-128 key must be 16 bytes" }
        require(ivBytes.size == 16) { "IV must be 16 bytes" }
        val cipher = Cipher.getInstance("AES/CBC/PKCS5Padding")
        cipher.init(Cipher.ENCRYPT_MODE, SecretKeySpec(keyBytes, "AES"), IvParameterSpec(ivBytes))
        return Base64.getEncoder().encodeToString(cipher.doFinal(plain.toByteArray(Charsets.UTF_8)))
    }
}
```

`SecretBox.kt`：`AndroidKeystoreSecretBox` 用 `KeyGenParameterSpec`（AES/GCM/NoPadding，alias `idcsmart_client_key`）seal/open（Base64 编码 `iv+cipher`）；`AesKeyBox(key: ByteArray)` 用于 JVM 单测（同样 GCM 逻辑）。

`TokenStore.kt`：DataStore key `jwt_sealed`；`@Volatile cached`；`save(jwt)` → seal 后写 DataStore 并更新 StateFlow；`token()` 返回内存值；启动时 `load()` 解密读入。JVM 测试用 `AesKeyBox` + 内存 fake DataStore 验证 seal/open 往返与 clear。

- [ ] **Step 4: 测试通过**。

- [ ] **Step 5: 提交**：`feat(auth): AES 密码加密与 Keystore 会话存储`

### Task 5: 认证仓库、登录/注册/找回密码与二次验证 UI

**Files:**
- Create: `core/auth/AuthApi.kt`, `AuthModels.kt`, `AuthRepository.kt`
- Create: `feature/auth/LoginScreen.kt`, `LoginViewModel.kt`, `CaptchaParser.kt`
- Test: `LoginViewModelTest.kt`, `CaptchaParserTest.kt`

**Interfaces:**
- Consumes: Task 3 `ApiClient`、Task 4 `TokenStore`、Task 2 `AppConfig`。
- Produces: `AuthRepository.login(type, account, secret, remember, captcha, token, verify): LoginResult`；`LoginResult.Success(jwt)`、`LoginResult.NeedVerify(clientId, methods, verifyToken)`；`CaptchaParser.parse(html): Captcha(token, imageUrl)`。

- [ ] **Step 1: 失败测试（CaptchaParser 解析 tp_captcha HTML）**

```kotlin
class CaptchaParserTest {
    @Test fun `extracts token and image`() {
        val html = "<div><input type=\"hidden\" name=\"token\" value=\"abc123\">" +
            "<img src=\"/console/v1/captcha?t=abc123\" /></div>"
        val c = CaptchaParser.parse(html)!!
        assertEquals("abc123", c.token)
        assertTrue(c.imagePath.startsWith("/console/v1/captcha"))
    }
}
```

- [ ] **Step 2: 确认失败**。

- [ ] **Step 3: 实现依赖真实契约**

- `AuthApi`：`@POST("login")`（body：type/account/phone_code/code/password/remember_password/captcha/token/security_verify_method/security_verify_value/security_verify_token/certify_id）、`@POST("register")`、`@POST("account/password_reset")`、`@GET("captcha")`、`@GET("common")`、`@POST("phone/code")`、`@POST("email/code")`、`@POST("logout")`。
- 登录请求密码字段用 `AesPasswordCipher.encrypt(password, cfg.aesKey, cfg.aesIv)`；`LoginData` 解析 `jwt`、`need_security_verify`、`client_id`、`available_methods`、`security_verify_token`。
- 401/400 映射：`ApiResponse.status != 200` 时抛 `ApiException(msg, data JsonElement)`；NeedVerify 判定依据 `data.need_security_verify == true`。
- 登录页：站点名标题、Logo 占位、账号/密码/记住我、密码/验证码两种 tab、图形验证码区域（需要时显示，点击刷新）、错误 Snackbar、登录 loading 禁用；Debug 长按 Logo 弹地址输入框（调用 `ConfigRepository.overrideBaseUrl`）。
- 二次验证：若 NeedVerify，展示可用方式（operate_password/email_code/phone_code/certification），验证码方式可发送（`email/code`/`phone/code`），提交后带 `security_verify_token` 重试登录。
- 注册/找回密码：手机/邮箱 + 验证码 + 密码，成功后直接写入 JWT 进入主界面。

- [ ] **Step 4: 测试与构建**：`./gradlew :app:testDebugUnitTest :app:assembleDebug`。

- [ ] **Step 5: 真机冒烟**：安装 APK，用 `buyer@test.com` 登录成功（base URL 指向 `http://192.168.3.29/`）。

- [ ] **Step 6: 提交**：`feat(auth): 登录/注册/找回密码/二次验证`

### Task 6: 应用壳（底部导航、会话门禁、退出）

**Files:**
- Create: `core/ui/AppScaffold.kt`、`core/ui/theme/Theme.kt`、`core/ui/components/*`（Loading/Empty/Error）
- Create: `feature/home/HomeScreen.kt`（占位数据 + 后续接入 index）、`feature/product/ProductListScreen.kt`（占位）、`feature/order/OrderListScreen.kt`（占位）、`feature/ticket/TicketListScreen.kt`（占位）、`feature/account/AccountScreen.kt`（占位）
- Modify: `MainActivity.kt` → `NavHost`
- Test: `AppNavigationTest.kt`（Compose，登录→首页切换）

**Interfaces:**
- Produces: 路由常量 `Routes.LOGIN/HOME/PRODUCTS/ORDERS/TICKETS/ACCOUNT/WEBVIEW`；`AppScaffold` 底部五项导航；`SessionEvents.unauthorized` 触发跳登录并清栈。

- [ ] Steps：TDD 验证导航（`composeTestRule.setContent { AppNav() }`，断言底部 tab 切换）；实现 `NavHost` + 底部导航 + 401 收集（`LaunchedEffect` collect → navigate LOGIN）；退出登录调用 `logout` 接口后清 Token 跳登录；主题（深蓝 `#1F3A93`）应用到 MaterialTheme。`./gradlew testDebugUnitTest && assembleDebug`，提交 `feat(shell): 底部导航与 401 会话门禁`。

### Task 7: WebView 桥（VNC / 支付 HTML / 富文本）

**Files:**
- Create: `core/web/WebViewActivity.kt`、`core/web/WebCookieBridge.kt`
- Test: `WebCookieBridgeTest.kt`

**Interfaces:**
- Produces: `WebCookieBridge.cookieFor(baseUrl, jwt): String`（生成 `idcsmart_jwt=<jwt>; Path=/`）；`WebViewActivity.newIntent(context, url, html: String? = null)`。

- [ ] Steps：单测 cookie 字符串；实现 Activity：`applyStoredOverride` 后调用 `ConfigRepository` 取 baseUrl 生成 cookie，`WebView` 开启 JS/DO，`shouldOverrideUrlLoading` 拦截 `alipays://`、`weixin://`（Intent 唤起，失败提示），其他外链跳系统浏览器；`html != null` 时 `loadDataWithBaseURL`；返回键处理历史。构建+测试后提交 `feat(web): WebView 登录态注入与支付 scheme 桥`。

### Task 8: 支付图标匹配（预留，Task 9 交易链路使用）

**Files:**
- Create: `core/ui/gateway/GatewayIconResolver.kt`、`GatewayIcon.kt`
- Create: `res/drawable/gateway_wechat.xml`、`gateway_alipay.xml`、`gateway_wallet.xml`、`gateway_bank.xml`、`gateway_generic.xml`
- Test: `GatewayIconResolverTest.kt`

**Interfaces:**
- Produces: `enum class GatewayKind { WECHAT, ALIPAY, BALANCE, BANK, GENERIC }`；`GatewayIconResolver.resolve(name: String, title: String): GatewayKind`。

- [ ] 单测用例：`("WxPay","")->WECHAT`、`("","微信支付")->WECHAT`、`("AliPayDmf","支付宝")->ALIPAY`、`("credit","余额")->BALANCE`、`("user_custom","银行转账")->BANK`、`("foo","bar")->GENERIC`。实现：先 name 后 title，含 `wx|wechat|weixin|微信`、`ali|alipay|支付宝`、`credit|balance|余额`、`bank|transfer|银行|转账`；Compose `GatewayIcon(kind)` 用内置矢量（微信绿气泡、支付宝蓝圆字、钱包、银行、通用）。提交 `feat(pay): 支付图标按名称自动匹配`。

### Task 9: 开源文档、LICENSE 与 Release 构建

**Files:**
- Create: `README.md`、`LICENSE`、`NOTICE`、`.gitignore`、`docs/FORK_GUIDE.md`
- Create: `keystore/`（不入库，仅本机）

**README 必含（按 Spec §4.4 逐条写实）：**
1. 项目简介、功能清单、截图（待后续补充）；
2. **三步接入自己的站点**：改 `app/src/main/assets/app_config.json` 的 `base_url`/`site_name`（如站点改过 `config/idcsmart.php` 的 aes 配置则同步 `aes_key`/`aes_iv`）；换 `strings.xml` 的 `app_name`、`res/drawable/ic_logo_placeholder.xml`、`colors.xml`/主题色；可选改 `applicationId`；
3. 支付图标：`GatewayIconResolver` 规则表 + 替换 `gateway_*.xml` 方法；站点网关标题含"微信/支付宝/余额/银行"即自动匹配；
4. 构建：安装 SDK、`./gradlew assembleRelease`；签名 keystore 生成命令 `keytool -genkeypair ...`；
5. 常见问题：HTTP 明文与 HTTPS 建议、登录 IP 校验、操作密码、插件未装时入口隐藏、VNC 依赖模块页；
6. 许可证 Apache-2.0 与免责声明。

- [ ] Steps：`curl -L -o LICENSE https://www.apache.org/licenses/LICENSE-2.0.txt`；写 `.gitignore`（`*.iml`、`.gradle/`、`local.properties`、`keystore/`、`build/`、`.idea/`）；写 README/NOTICE；生成 release keystore（`keytool -genkeypair -keystore keystore/idcsmart-release.jks -alias idcsmart -keyalg RSA -keysize 2048 -validity 36500 -storepass <本机密码> -dname "CN=IDC Client"`，密码只在本机 `keystore.properties`，不入库）；配置 `signingConfigs` 读取 `keystore.properties`；`./gradlew :app:assembleRelease` 出 APK；提交 `docs: 开源 README/Fork 指南/License` 与 `chore: release 签名构建`。

---

## Self-Review 记录

- Spec §3 Phase 1 的认证/首页/商品/购物车/订单/产品/模块/账户/工单/记录由本计划（基座+认证壳层）与后续 3 份计划（交易链路、产品模块、账户工单）覆盖；本计划显式产出：认证全套、壳层、WebView、支付图标、开源文档。
- 无占位符；Task 8 图标资源为自绘矢量（非官方 logo 复制），README 注明可替换。
- 类型一致性：`ApiResponse`/`AppConfig`/`SecretBox`/`TokenStore` 在后续任务中沿用同一命名。