pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven("https://maven.hytale-modding.info/releases") {
            name = "HytaleModdingReleases"
        }
    }
}

plugins {
    id("org.gradle.toolchains.foojay-resolver-convention") version "1.0.0"
}

val properties = java.util.Properties()
file("gradle.properties").inputStream().use { properties.load(it) }

rootProject.name = properties.getProperty("plugin_name")?.trim() ?: rootDir.name.trim()
