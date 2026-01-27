pluginManagement {
    repositories {
        gradlePluginPortal()
        mavenCentral()
    }
}

val properties = java.util.Properties()
file("gradle.properties").inputStream().use { properties.load(it) }

rootProject.name = properties.getProperty("plugin_name")?.trim() ?: rootDir.name.trim()
