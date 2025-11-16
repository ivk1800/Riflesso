plugins {
    kotlin("jvm")
    alias(libs.plugins.buildconfig)
    id("java-gradle-plugin")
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

dependencies {
    implementation(kotlin("gradle-plugin-api"))
    implementation(project(":compiler-plugin"))
}

buildConfig {
    val compilerPluginGroup = providers.gradleProperty("pluginGroup").get()
    val compilerPluginName = providers.gradleProperty("compilerPluginName").get()
    packageName(compilerPluginGroup)

    buildConfigField("String", "KOTLIN_PLUGIN_ID", "\"${compilerPluginGroup}.${compilerPluginName}\"")
    buildConfigField("String", "KOTLIN_PLUGIN_GROUP", "\"$compilerPluginGroup\"")
    buildConfigField("String", "KOTLIN_PLUGIN_NAME", "\"${compilerPluginName}\"")
    buildConfigField("String", "KOTLIN_PLUGIN_VERSION", "\"${providers.gradleProperty("libraryPluginVersion").get()}\"")
}

publishing {
    repositories {
        mavenLocal()
    }
}

gradlePlugin {
    plugins {
        create("Riflesso") {
            id = rootProject.group.toString()
            displayName = "Riflesso"
            description = "Riflesso"
            version = providers.gradleProperty("libraryPluginVersion").get()
            implementationClass = "ru.ivk1800.riflesso.RiflessoGradlePlugin"
        }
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
        artifactId = "gradle-plugin",
        version = providers.gradleProperty("libraryPluginVersion").get(),
    )

    pom {
        name = "Riflesso gradle plugin"
        description = "Riflesso gradle plugin"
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