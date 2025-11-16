plugins {
    alias(libs.plugins.kotlin).apply(false)
    alias(libs.plugins.intelliJPlatform).apply(false)
    alias(libs.plugins.changelog).apply(false)
    alias(libs.plugins.multiplatform).apply(false)
    alias(libs.plugins.compose).apply(false)
    alias(libs.plugins.compose.compiler).apply(false)
    alias(libs.plugins.hotReload).apply(false)
    alias(libs.plugins.androidLibrary) apply false
    alias(libs.plugins.kotlin.serialization).apply(false)
    alias(libs.plugins.publish).apply(false)
    alias(libs.plugins.detekt)
    alias(libs.plugins.buildconfig)
    alias(libs.plugins.dependencyGuard).apply(false)
//    id("ru.ivk1800.riflesso.plugin") version "0.1.0-SNAPSHOT" apply false
}

allprojects {
    group = providers.gradleProperty("pluginGroup").get()
}

subprojects {
    apply(plugin = "io.gitlab.arturbosch.detekt")

    detekt {
        config.setFrom("$rootDir/detekt.yml")
        source.setFrom(
            files(
                "src/commonMain/kotlin",
                "src/jvmMain/kotlin",
                "src/jsMain/kotlin",
                "src/main/kotlin",
            ),
        )
    }

    dependencies {
        detektPlugins("io.gitlab.arturbosch.detekt:detekt-formatting:1.23.7")
    }
}
