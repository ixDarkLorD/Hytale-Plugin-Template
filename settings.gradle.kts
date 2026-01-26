pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
        maven("https://raw.githubusercontent.com/ixDarkLorD/ModResources/main/maven/") {
            name = "Dark Mod Resources"
        }
    }
}

val properties = java.util.Properties()
file("gradle.properties").inputStream().use { properties.load(it) }

rootProject.name = properties.getProperty("plugin_name")?.trim() ?: rootDir.name.trim()
