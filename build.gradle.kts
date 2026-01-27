plugins {
    java
    `maven-publish`
    id("net.janrupf.hytale-dev") version "0.2.0"
}

group = property("maven_group") as String
version = property("plugin_version") as String

repositories {
    mavenCentral()
    maven("https://maven.hytale-modding.info/releases") {
        name = "HytaleModdingReleases"
    }
}

hytale {
    manifest {
        group(property("plugin_group") as String)
        name(property("plugin_name") as String)
        description(property("plugin_description") as String)
        author {
            name(property("plugin_author") as String)
        }
        website(property("plugin_website") as String)
        main(property("plugin_main_entrypoint") as String)
        version(property("plugin_version") as String)
        serverVersion(property("server_version") as String)
    }
}

dependencies {
    compileOnly(hytaleServer())
    runtimeOnly("com.buuz135:BetterModlist:1.+")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(property("java_version") as String))
    }
    withSourcesJar()
    withJavadocJar()
}

tasks.withType<Javadoc>().configureEach {
    val options = options as StandardJavadocDocletOptions
    options.addStringOption("Xdoclint:none", null)
    options.addBooleanOption("quiet", true)
}

publishing {
    repositories {}
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
        }
    }
}
