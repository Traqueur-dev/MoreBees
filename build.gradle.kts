plugins {
    id("java-library")
    id("com.gradleup.shadow") version "9.0.0"
    id("xyz.jpenilla.run-paper") version "3.0.2"
    id("re.alwyn974.groupez.repository") version "1.0.0"
}

val targetFolder: File = rootProject.file("target")
val apiFolder: File = rootProject.file("target-api")

allprojects {
    group = "fr.traqueur"
    version = rootProject.property("version") as String

    apply(plugin = "java-library")
    apply(plugin = "com.gradleup.shadow")
    apply(plugin = "re.alwyn974.groupez.repository")

    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://repo.groupez.dev/releases")
        maven("https://repo.groupez.dev/snapshots")
    }

    dependencies {
        compileOnly("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")

        // Runtime libraries — resolved at runtime by MoreBeesLoader (see plugin.yml `libraries:`).
        compileOnly("dev.traqueur.commands:platform-bukkit:6.0.0")
        compileOnly("dev.traqueur.commands:addon-brigadier:6.0.0")
        compileOnly("fr.traqueur.structura:structura-core:2.0.0")

        // In the jar of the plugin: downloaded by the server, it could not reach the items of Nexo, Oraxen or ItemsAdder.
        compileOnly("dev.traqueur.recipes:core:4.0.0")

        // Tests run without a server: they need the Bukkit types and Structura to read the bundled files.
        testImplementation("io.papermc.paper:paper-api:1.21.4-R0.1-SNAPSHOT")
        testImplementation("fr.traqueur.structura:structura-core:2.0.0")
        testImplementation(platform("org.junit:junit-bom:5.14.5"))
        testImplementation("org.junit.jupiter:junit-jupiter")
        // Gradle 9 no longer provides the JUnit Platform launcher, it has to be declared.
        testRuntimeOnly("org.junit.platform:junit-platform-launcher")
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

    tasks.named<Jar>("shadowJar") {
        archiveBaseName.set(rootProject.name)
        archiveVersion.set(rootProject.version.toString())
        archiveClassifier.set("")
    }

    tasks.named("build") {
        dependsOn("shadowJar")
    }
}

repositories {
    maven("https://mvn.lumine.io/repository/maven-public/")
    maven("https://repo.oraxen.com/releases")
    maven("https://repo.nexomc.com/releases")
    maven("https://jitpack.io")
    maven("https://maven.enginehub.org/repo/")
}

dependencies {
    implementation(project(":api"))

    // Shaded into the jar and relocated to avoid clashes.
    implementation("org.bstats:bstats-bukkit:3.1.0")

    // Shaded but not relocated: BeePlugin gives it to the plugins that use the API.
    implementation("dev.traqueur.recipes:core:4.0.0")

    // Provided by the server, used to turn debug messages on.
    compileOnly("org.apache.logging.log4j:log4j-core:2.24.1")

    // Optional plugin integrations — wired via the Hooks enum, present only if the plugin is installed.
    compileOnly("com.ticxo.modelengine:ModelEngine:R4.0.8")
    compileOnly("beer.devs:itemsadder-api:4.0.17")
    compileOnly("io.th0rgal:oraxen:1.191.0")
    compileOnly("com.nexomc:nexo:1.9.0")
    compileOnly("com.github.Zrips:Jobs:v5.2.6.2") {
        isTransitive = false
    }
    compileOnly("com.github.Zrips:CMILib:1.5.9.6")
    compileOnly("com.sk89q.worldguard:worldguard-bukkit:7.0.13")
}

tasks {
    shadowJar {
        destinationDirectory.set(targetFolder)
        relocate("org.bstats", "fr.traqueur.morebees.libs.bstats")
    }

    runServer {
        minecraftVersion("1.21.4")
    }

    processResources {
        filteringCharset = "UTF-8"
        filesMatching("plugin.yml") {
            expand("version" to project.version)
        }
    }

    register<Delete>("cleanTarget") {
        delete(targetFolder)
        delete(apiFolder)
    }

    named("clean") {
        dependsOn("cleanTarget")
    }
}
