plugins {
    java
    `maven-publish`
    id("hytale-mod") version "0.+"
}

group = property("maven_group") as String
version = property("plugin_version") as String

val appData = System.getenv("APPDATA")
    ?: "${System.getenv("HOME")}/.var/app/com.hypixel.HytaleLauncher/data"

val hytaleInstallDir = file("$appData/Hytale/install/release")
val hytaleAssets = file("$hytaleInstallDir/package/game/latest/Assets.zip")

repositories {
    mavenCentral()
    mavenLocal()
    maven("https://maven.hytale-modding.info/releases") {
        name = "HytaleModdingReleases"
    }
}

hytale {
    runConfigName = "Run Hytale Server"

    val modPaths = mutableListOf<String>()
    val loadUserMods = findProperty("load_user_mods")?.toString()?.toBoolean() ?: false

    if (loadUserMods) {
        modPaths.add("$appData/UserData/Mods")
    }

    if (modPaths.isNotEmpty()) {
        programArgs.add("--mods=${modPaths.joinToString(",")}")
    }
}

dependencies {
    compileOnly("org.jetbrains:annotations:26.0.2-1")
    compileOnly("org.jspecify:jspecify:1.0.0")
    compileOnly(files(hytaleAssets))
    runtimeOnly("com.buuz135:BetterModlist:1.+")
}

java {
    toolchain {
        languageVersion.set(JavaLanguageVersion.of(property("java_version").toString().toInt()))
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

tasks.named("compileJava") {
    dependsOn(verifyHytaleInstall)
}

val serverRunDir = file("$projectDir/run")
if (!serverRunDir.exists() && serverRunDir.mkdirs()) {
    logger.lifecycle("📁 Created run directory at: $serverRunDir")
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
    doFirst { logger.lifecycle("📦 Building JAR for project '${project.name}' with version '$version'") }
}

publishing {
    repositories {}
    publications {
        create<MavenPublication>("maven") {
            from(components["java"])
        }
    }
}

tasks.register("printHytaleDir") {
    group = "hytale"
    description = "Prints the resolved Hytale directories"
    doLast {
        logger.lifecycle("🗂 Hytale install dir: $hytaleInstallDir")
        logger.lifecycle("📂 Exists: ${hytaleInstallDir.exists()}")
        logger.lifecycle("📦 Assets ZIP: $hytaleAssets")
        logger.lifecycle("📂 Exists: ${hytaleAssets.exists()}")
    }
}

val verifyHytaleInstall by tasks.registering {
    group = "hytale"
    description = "Verifies that Hytale assets exist"
    doLast {
        if (!hytaleAssets.exists()) {
            throw GradleException(
                "\u001B[31m❌ Hytale assets ZIP not found at:\n$hytaleAssets\nPlease make sure Hytale is installed correctly.\u001B[0m"
            )
        } else {
            logger.lifecycle("✅ Verified Hytale assets at: $hytaleAssets")
        }
    }
}

val syncAssets by tasks.register<Copy>("syncAssets") {
    group = "hytale"
    description = "Incrementally syncs assets back to source"

    val sourceDir = layout.buildDirectory.dir("resources/main")
    val targetDir = file("src/main/resources")

    from(sourceDir)
    into(targetDir)

    exclude("manifest.json")

    duplicatesStrategy = DuplicatesStrategy.EXCLUDE

    inputs.dir(sourceDir)
    outputs.dir(targetDir)

    doFirst {
        logger.lifecycle("🔄 Syncing generated assets back to source…")
    }

    doLast {
        logger.lifecycle("✅ Asset sync complete")
    }
}

afterEvaluate {
    listOf("runServer", "server").forEach { name ->
        tasks.findByName(name)?.finalizedBy(syncAssets)
    }
}

tasks.register("printJavaDebugInfo") {
    group = "debug"
    description = "Prints basic Java runtime info"
    doLast {
        val name = System.getProperty("java.vm.name")
        val version = System.getProperty("java.version")
        val vendor = System.getProperty("java.vendor")
        logger.lifecycle("\u001B[36m🖥 Java: $name, version $version, vendor $vendor\u001B[0m")

    }
}

gradle.taskGraph.whenReady {
    tasks.findByName("printJavaDebugInfo")?.let {
        it.actions.forEach { action -> action.execute(it) }
    }
}

val generateVSCodeLaunch by tasks.registering {
    group = "setup"
    description = "Generates the VSCode launch.json"
    doLast {
        val vscodeDir = file("$projectDir/.vscode")
        if (!vscodeDir.exists()) return@doLast

        val launchFile = file("$vscodeDir/launch.json")

        val launchConfig = mapOf(
            "version" to "0.2.0",
            "configurations" to listOf(
                mapOf(
                    "type" to "gradle",
                    "name" to "Run Hytale Server",
                    "request" to "launch",
                    "gradleTask" to ":runServer",
                    "cwd" to $$"${workspaceFolder}/run"
                )
            )
        )

        launchFile.writeText(
            groovy.json.JsonOutput.prettyPrint(
                groovy.json.JsonOutput.toJson(launchConfig)
            )
        )
        logger.lifecycle("🟢 VSCode launch.json generated/updated")
    }
}

gradle.taskGraph.whenReady {
    val vscodeDir = file("$projectDir/.vscode")
    if (vscodeDir.exists()) {
        tasks.findByName("generateVSCodeLaunch")?.let {
            it.actions.forEach { action -> action.execute(it) }
        }
    }
}
