pluginManagement {
    // 阿里云镜像对海外（如 GitHub Actions）不稳定，CI 下只用官方仓库；可用 -PuseAliyunMirrors=true|false 覆盖
    val useAliyunMirrors = providers.gradleProperty("useAliyunMirrors").orNull?.toBoolean()
        ?: (System.getenv("CI") != "true")
    repositories {
        if (useAliyunMirrors) {
            maven("https://maven.aliyun.com/repository/google")
            maven("https://maven.aliyun.com/repository/gradle-plugin")
            maven("https://maven.aliyun.com/repository/public")
        }
        google()
        mavenCentral()
        gradlePluginPortal()
    }
}
dependencyResolutionManagement {
    val useAliyunMirrors = providers.gradleProperty("useAliyunMirrors").orNull?.toBoolean()
        ?: (System.getenv("CI") != "true")
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        if (useAliyunMirrors) {
            maven("https://maven.aliyun.com/repository/google")
            maven("https://maven.aliyun.com/repository/public")
        }
        google()
        mavenCentral()
    }
}
rootProject.name = "idcsmart-client"
include(":app")