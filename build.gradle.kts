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

repositories {
    // Until Ingenia 0.1.0 is on Maven Central: run "./gradlew publishToMavenLocal" in its repository first
    mavenLocal {
        content { includeGroup("dev.traqueur.ingenia") }
    }
    maven("https://mvn.lumine.io/repository/maven-public/")
    maven("https://repo.oraxen.com/releases")
    maven("https://repo.nexomc.com/releases")
    maven("https://repo.momirealms.net/releases/")
    maven("https://jitpack.io")
    maven("https://maven.enginehub.org/repo/")
}

dependencies {
    implementation(project(":api"))

    // Downloaded at startup by MoreBeesLoader, which reads them in plugin.yml.
    compileOnly(libs.bundles.downloaded)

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
}

tasks {
    build {
        dependsOn(shadowJar)
    }

    shadowJar {
        archiveClassifier.set("")
        destinationDirectory.set(targetFolder)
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
    }

    processResources {
        filteringCharset = "UTF-8"
        val pluginProperties = mapOf(
            "version" to project.version,
            "minecraft" to libs.versions.minecraft.get(),
            "libraries" to libs.bundles.downloaded.get().joinToString { "\"$it\"" }
        )
        // Without this, a new library alone would not write plugin.yml again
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
