plugins {
    java
    `maven-publish`
    id("net.ixdarklord.hytale-devkit") version "1.+"
}

group = property("maven_group") as String
version = property("plugin_version") as String

repositories {
    mavenCentral()
    mavenLocal()
    maven("https://maven.hytale-modding.info/releases") {
        name = "HytaleModdingReleases"
    }
}

hytale {
    allowUserMods = findProperty("load_user_mods")?.toString()?.toBoolean() ?: false
}

dependencies {
    runtimeOnly("com.buuz135:BetterModlist:1.+")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(property("java_version").toString()))
    }
    withSourcesJar()
    withJavadocJar()
}

tasks.named<ProcessResources>("processResources") {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE

    val replaceProperties = mapOf(
        "plugin_group" to findProperty("plugin_group"),
        "plugin_maven_group" to project.group,
        "plugin_name" to findProperty("plugin_name"),
        "plugin_version" to findProperty("plugin_version"),
        "plugin_description" to findProperty("plugin_description"),
        "plugin_website" to findProperty("plugin_website"),
        "plugin_main_entrypoint" to findProperty("plugin_main_entrypoint"),
        "plugin_author" to findProperty("plugin_author"),
        "server_version" to findProperty("server_version")
    )

    inputs.properties(replaceProperties)

    filesMatching("manifest.json") {
        expand(replaceProperties)
    }
}

sourceSets {
    named("main") {
        java.srcDirs("src/main/java")
        resources {
            srcDirs("src/main/resources")
            exclude(".idea/**")
        }
    }
    named("test") {
        java.srcDirs("src/test/java")
        resources {
            srcDirs("src/test/resources")
            exclude(".idea/**")
        }
    }
}

tasks.withType<Jar>().configureEach {
    duplicatesStrategy = DuplicatesStrategy.EXCLUDE
    exclude(".idea/**")

    manifest {
        attributes(
            "Specification-Title" to rootProject.name,
            "Specification-Version" to version,
            "Implementation-Title" to project.name,
            "Implementation-Version" to (System.getenv("COMMIT_SHA_SHORT")?.let {
                "$version-$it"
            } ?: version.toString())
        )
    }
}

publishing {
    repositories {}
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
        }
    }
}
