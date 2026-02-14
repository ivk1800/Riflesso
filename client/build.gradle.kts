plugins {
    alias(libs.plugins.multiplatform)
    alias(libs.plugins.kotlin.serialization)
    alias(libs.plugins.androidLibrary)
    alias(libs.plugins.publish)
}

java {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
}

tasks.withType<org.jetbrains.kotlin.gradle.tasks.KotlinJvmCompile>().configureEach {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
    }
}

kotlin {
    androidTarget {
        publishLibraryVariants("release")
        compilerOptions {
            jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_11)
        }
    }

    jvm()

    sourceSets {
        commonMain.dependencies {
            implementation(libs.kotlinx.serialization.json)
            implementation(libs.kotlinx.coroutines.core)
            implementation(libs.ktor.network)
        }
    }
}

publishing {
    publications {
        withType<MavenPublication>().configureEach {
            groupId = providers.gradleProperty("pluginGroup").get()
            version = providers.gradleProperty("libraryPluginVersion").get()
        }
    }
    repositories {
        mavenLocal()
    }
}

android {
    namespace = providers.gradleProperty("pluginGroup").get()
    compileSdk = libs.versions.android.compileSdk.get().toInt()

    defaultConfig {
        minSdk = libs.versions.android.minSdk.get().toInt()
    }
}

val isDev = gradle.startParameter.projectProperties["isDev"]?.toBoolean() != false

mavenPublishing {
    publishToMavenCentral()
    if (!isDev) {
        signAllPublications()
    }

    coordinates(
        groupId = providers.gradleProperty("pluginGroup").get(),
        artifactId = "client",
        version = providers.gradleProperty("libraryPluginVersion").get(),
    )

    pom {
        name = "Riflesso client"
        description = "Riflesso client to interact with the IntelliJ plugin"
        inceptionYear = "2025"
        url = "https://github.com/ivk1800/Riflesso/"
        licenses {
            license {
                name = "MIT License"
                url = "https://github.com/ivk1800/Riflesso/blob/dev/LICENSE/"
                distribution = "https://mit-license.org/"
            }
        }
        developers {
            developer {
                id.set("ivk1800")
                name.set("Ivan")
                url.set("https://github.com/ivk1800/")
            }
        }
        scm {
            url.set("https://github.com/ivk1800/Riflesso/")
            connection.set("scm:git:git://github.com/ivk1800/Riflesso.git")
            developerConnection.set("scm:git:ssh://git@github.com/ivk1800/Riflesso.git")
        }
    }
}
