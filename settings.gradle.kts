rootProject.name = "nexcore"

// Plugin management for customer environment
pluginManagement {
    repositories {
        // Customer's Gradle Plugin Portal mirror
        maven {
            url = uri("https://nexus.skax.co.kr/repository/gradle-raw-proxy/")
            isAllowInsecureProtocol = true
        }

        // Local Maven cache
        mavenLocal()

        // Customer's Maven repository (for plugin dependencies)
        maven {
            url = uri("https://nexus.skax.co.kr/repository/maven-public/")
            isAllowInsecureProtocol = true
        }
    }
}




