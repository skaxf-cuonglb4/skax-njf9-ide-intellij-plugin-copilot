plugins {
    id("java")
    id("org.jetbrains.kotlin.jvm") version "2.1.0"
    id("org.jetbrains.intellij.platform") version "2.7.1"
}

group = "com.nexcore"
version = "1.0-SNAPSHOT"

repositories {
    // Customer's Maven repository (use their internal Maven repo URL)
    maven {
        url = uri("https://nexus.skax.co.kr/repository/maven-public/")
        isAllowInsecureProtocol = true // Remove if using HTTPS
        // credentials {
        //     username = project.findProperty("mavenUser") as String? ?: System.getenv("MAVEN_USERNAME")
        //     password = project.findProperty("mavenPassword") as String? ?: System.getenv("MAVEN_PASSWORD")
        // }
    }

    // Fallback to local Maven cache (good for offline work)
    mavenLocal()

    // Customer's Gradle Plugin repository
    maven {
        url = uri("https://nexus.skax.co.kr/repository/gradle-raw-proxy/")
        isAllowInsecureProtocol = true
    }

    intellijPlatform {
        // IMPORTANT: Use local IDE installation - no JetBrains repo needed!
        // This allows the plugin to work without accessing JetBrains servers
        localPlatformArtifacts()

        // DO NOT enable defaultRepositories() as it requires JetBrains repo access
        // defaultRepositories()
    }
}

// Configure IntelliJ Platform Gradle Plugin
// Read more: https://plugins.jetbrains.com/docs/intellij/tools-intellij-platform-gradle-plugin.html
dependencies {
    intellijPlatform {
        // Use local IDE installation instead of downloading from internet
        // Replace the path with your actual IntelliJ IDEA installation path
        local("C:/Program Files/JetBrains/IntelliJ IDEA 2025.3.3")

        // Alternative: Use bundled plugin if available locally
        // create("IC", "2025.1.4.1")

        testFramework(org.jetbrains.intellij.platform.gradle.TestFrameworkType.Platform)

        // Add necessary plugin dependencies for compilation here, example:
        bundledPlugin("com.intellij.java")
    }

    // Add kotlinx-coroutines for async operations
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.8.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:1.8.0")

    implementation("org.springframework:spring-web:5.3.39") // or a compatible 5.x

}

intellijPlatform {

    buildSearchableOptions.set(false)
    instrumentCode.set(false)

    pluginConfiguration {
        ideaVersion {
            sinceBuild = "251"
        }

        changeNotes = """
            Initial version
        """.trimIndent()
    }
}

tasks {
    // Set the JVM compatibility versions
    withType<JavaCompile> {
        sourceCompatibility = "21"
        targetCompatibility = "21"
    }

    // Configure tests to use JUnit Platform
    test {
        useJUnitPlatform()
    }

}

kotlin {
    compilerOptions {
        jvmTarget.set(org.jetbrains.kotlin.gradle.dsl.JvmTarget.JVM_21)
    }
}
