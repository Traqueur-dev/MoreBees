plugins {
    id("java-library")
    alias(libs.plugins.shadow)
    alias(libs.plugins.run.paper)
    alias(libs.plugins.maven.publish) apply false
}

val targetFolder: File = rootProject.file("target")

allprojects {
    group = "dev.traqueur.morebees"
    version = rootProject.property("version") as String

    apply(plugin = "java-library")

    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
    }

    dependencies {
        compileOnly(rootProject.libs.paper.api)

        // Tests run without a server: they need the Bukkit types and Structura to read the bundled files.
        testImplementation(rootProject.libs.paper.api)
        testImplementation(rootProject.libs.structura)
        testImplementation(platform(rootProject.libs.junit.bom))
        testImplementation(rootProject.libs.junit.jupiter)
        // Gradle 9 no longer provides the JUnit Platform launcher, it has to be declared.
        testRuntimeOnly(rootProject.libs.junit.launcher)
    }

    java {
        toolchain.languageVersion = JavaLanguageVersion.of(21)
    }

    tasks.withType<JavaCompile>().configureEach {
        options.encoding = "UTF-8"
        options.release.set(21)
    }

    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
        testLogging {
            events("failed", "skipped")
            exceptionFormat = org.gradle.api.tasks.testing.logging.TestExceptionFormat.FULL
        }
    }
}

// The oldest and the newest versions that the hooks are checked with, in HookCompatibilityTest
val hookVersions = mapOf(
    "BetterModel-2.2.0" to listOf("io.github.toxicity188:bettermodel-api:2.2.0", "io.github.toxicity188:bettermodel-bukkit-api:2.2.0"),
    "BetterModel-3.0.1" to listOf("io.github.toxicity188:bettermodel-api:3.0.1", "io.github.toxicity188:bettermodel-bukkit-api:3.0.1"),
    "BetterModel-3.9.0" to listOf("io.github.toxicity188:bettermodel-api:3.9.0", "io.github.toxicity188:bettermodel-bukkit-api:3.9.0"),
    "CraftEngine-26.9.1" to listOf("net.momirealms:craft-engine-bukkit:26.9.1", "net.momirealms:craft-engine-core:26.9.1"),
    "CraftEngine-26.12.2" to listOf("net.momirealms:craft-engine-bukkit:26.12.2", "net.momirealms:craft-engine-core:26.12.2"),
    "ItemsAdder-4.0.17" to listOf("beer.devs:itemsadder-api:4.0.17"),
    "ItemsAdder-4.0.18" to listOf("beer.devs:itemsadder-api:4.0.18-beta-10"),
    "Jobs-5.2.6.2" to listOf("com.github.Zrips:Jobs:v5.2.6.2"),
    "Jobs-5.2.6.3" to listOf("com.github.Zrips:Jobs:v5.2.6.3"),
    "ModelEngine-4.0.8" to listOf("com.ticxo.modelengine:ModelEngine:R4.0.8"),
    "ModelEngine-4.2.0" to listOf("com.ticxo.modelengine:ModelEngine:R4.2.0"),
    "Nexo-1.9.0" to listOf("com.nexomc:nexo:1.9.0"),
    "Nexo-1.31.0" to listOf("com.nexomc:nexo:1.31.0"),
    "Oraxen-1.191.0" to listOf("io.th0rgal:oraxen:1.191.0"),
    "Oraxen-1.222.1" to listOf("io.th0rgal:oraxen:1.222.1"),
    "WorldGuard-7.0.13" to listOf("com.sk89q.worldguard:worldguard-bukkit:7.0.13", "com.sk89q.worldguard:worldguard-core:7.0.13"),
    "WorldGuard-7.0.22" to listOf("com.sk89q.worldguard:worldguard-bukkit:7.0.22", "com.sk89q.worldguard:worldguard-core:7.0.22"),
).mapValues { (_, modules) ->
    configurations.detachedConfiguration(*modules.map { dependencies.create(it) }.toTypedArray()).apply {
        isTransitive = false
        attributes {
            attribute(Usage.USAGE_ATTRIBUTE, objects.named(Usage.JAVA_API))
            attribute(LibraryElements.LIBRARY_ELEMENTS_ATTRIBUTE, objects.named(LibraryElements.JAR))
            // Only read by the test: the newest ones are not made for the Java of this build
            attribute(TargetJvmVersion.TARGET_JVM_VERSION_ATTRIBUTE, 99)
        }
    }
}

repositories {
    maven("https://mvn.lumine.io/repository/maven-public/")
    maven("https://repo.oraxen.com/releases")
    maven("https://repo.nexomc.com/releases")
    maven("https://repo.momirealms.net/releases/")
    maven("https://jitpack.io")
    maven("https://maven.enginehub.org/repo/")
}

dependencies {
    implementation(project(":api"))

    // Shaded too, but not relocated: their types are part of the API.
    implementation(libs.bundles.libraries)

    // Shaded into the jar and relocated to avoid clashes.
    implementation(libs.bstats)
    implementation(libs.ingenia)

    // Provided by the server, used to turn debug messages on.
    compileOnly(libs.log4j.core)

    // Optional plugin integrations — wired via the Hooks enum, present only if the plugin is installed.
    compileOnly(libs.modelengine)
    compileOnly(libs.itemsadder)
    compileOnly(libs.oraxen)
    // Its own dependencies clash with the ones of Paper
    compileOnly(libs.nexo) {
        isTransitive = false
    }
    compileOnly(libs.bundles.bettermodel) {
        isTransitive = false
    }
    compileOnly(libs.bundles.craftengine) {
        isTransitive = false
    }
    compileOnly(libs.jobs) {
        isTransitive = false
    }
    compileOnly(libs.cmilib)
    compileOnly(libs.worldguard)

    testImplementation(libs.asm)
}

// The example packs, zipped for the GitHub release: name of the zip to folder in examples/
val packs = mapOf(
    "Nexo" to "item-plugins/nexo",
    "Oraxen" to "item-plugins/oraxen",
    "ItemsAdder" to "item-plugins/itemsadder",
    "CraftEngine" to "item-plugins/craftengine",
    "Menus" to "menu-resource-pack",
    "Tools" to "tool-resource-pack",
    "Upgrades" to "upgrade-resource-pack",
).map { (name, folder) ->
    tasks.register<Zip>("zip${name}Pack") {
        from("examples/$folder") {
            exclude("preview.png")
        }
        archiveFileName.set("MoreBees-$name-pack-${project.version}.zip")
        destinationDirectory.set(targetFolder.resolve("packs"))
    }
}

tasks {
    build {
        dependsOn(shadowJar, packs)
    }

    shadowJar {
        archiveClassifier.set("")
        destinationDirectory.set(targetFolder)
        // The server downloads it, see plugin.yml
        dependencies {
            exclude(dependency("org.yaml:snakeyaml"))
        }
        relocate("org.bstats", "fr.traqueur.morebees.libs.bstats")
        relocate("fr.traqueur.ingenia", "fr.traqueur.morebees.libs.ingenia")
    }

    runServer {
        minecraftVersion(libs.versions.minecraft.get())
    }

    test {
        // The tests read these files
        inputs.dir("docs")
        inputs.dir("examples")
        inputs.file("README.md")

        val hooks = sourceSets.main.get().output.classesDirs
        inputs.files(hooks)
        inputs.files(hookVersions.values)
        doFirst {
            systemProperty("hooks.classes", hooks.asPath)
            hookVersions.forEach { (name, jars) -> systemProperty("hooks.version.$name", jars.asPath) }
        }
    }

    processResources {
        filteringCharset = "UTF-8"
        val pluginProperties = mapOf(
            "version" to project.version,
            "minecraft" to libs.versions.minecraft.get(),
            "snakeyaml" to libs.versions.snakeyaml.get()
        )
        // Without this, a new version alone would not write plugin.yml again
        inputs.properties(pluginProperties)
        filesMatching("plugin.yml") {
            expand(pluginProperties)
        }
    }

    register<Delete>("cleanTarget") {
        delete(targetFolder)
    }

    named("clean") {
        dependsOn("cleanTarget")
    }
}
