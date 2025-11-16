plugins {
    kotlin("jvm")
    alias(libs.plugins.buildconfig)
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
    compileOnly(kotlin("compiler"))
}

buildConfig {
    useKotlinOutput {
        internalVisibility = true
    }

    packageName(group.toString())
    val compilerPluginGroup = providers.gradleProperty("pluginGroup").get()
    val compilerPluginName = providers.gradleProperty("compilerPluginName").get()

    buildConfigField("String", "KOTLIN_PLUGIN_ID", "\"${compilerPluginGroup}.${compilerPluginName}\"")
}

kotlin {
    compilerOptions {
        optIn.add("org.jetbrains.kotlin.compiler.plugin.ExperimentalCompilerApi")
        optIn.add("org.jetbrains.kotlin.ir.symbols.UnsafeDuringIrConstructionAPI")
    }
}

publishing {
    publications {
        create<MavenPublication>("mavenJava") {
            groupId = providers.gradleProperty("pluginGroup").get()
            version = providers.gradleProperty("libraryPluginVersion").get()
            artifactId = providers.gradleProperty("compilerPluginName").get()
            from(components["kotlin"])
        }
    }
    repositories {
        mavenLocal()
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
        artifactId = providers.gradleProperty("compilerPluginName").get(),
        version = providers.gradleProperty("libraryPluginVersion").get(),
    )

    pom {
        name = "Riflesso compiler plugin"
        description = "Riflesso compiler plugin for gradle plugin"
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

tasks.named("publishMavenJavaPublicationToMavenCentralRepository") {
    dependsOn("signMavenPublication", "signMavenJavaPublication")
}
afterEvaluate {
    tasks.named("publishMavenPublicationToMavenCentralRepository") {
        dependsOn("signMavenJavaPublication")
    }
}
