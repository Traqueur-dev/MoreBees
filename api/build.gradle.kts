import com.vanniktech.maven.publish.JavaLibrary
import com.vanniktech.maven.publish.JavadocJar
import com.vanniktech.maven.publish.SourcesJar

plugins {
    alias(libs.plugins.maven.publish)
}

dependencies {
    // Their types are part of the API: a plugin that compiles against it gets them too.
    compileOnlyApi(libs.commands.bukkit)
    compileOnlyApi(libs.recipes)
    compileOnlyApi(libs.structura)
}

tasks.withType<Javadoc>().configureEach {
    options.encoding = "UTF-8"
}

// Maven Central. The credentials and the signing key come from the environment of the release workflow.
mavenPublishing {
    configure(JavaLibrary(javadocJar = JavadocJar.Javadoc(), sourcesJar = SourcesJar.Sources()))
    coordinates(project.group.toString(), "api", project.version.toString())
    publishToMavenCentral()
    // Signed when a key is given: always in the release workflow, never needed for a local build
    if (providers.gradleProperty("signingInMemoryKey").isPresent) {
        signAllPublications()
    }

    pom {
        name.set("MoreBees API")
        description.set("API of MoreBees, a Paper plugin that adds custom bees")
        inceptionYear.set("2025")
        url.set("https://github.com/Traqueur-dev/MoreBees")
        licenses {
            license {
                name.set("MIT License")
                url.set("https://opensource.org/licenses/MIT")
                distribution.set("repo")
            }
        }
        developers {
            developer {
                id.set("traqueur")
                name.set("Traqueur")
                url.set("https://github.com/Traqueur-dev")
            }
        }
        scm {
            connection.set("scm:git:git://github.com/Traqueur-dev/MoreBees.git")
            developerConnection.set("scm:git:ssh://git@github.com/Traqueur-dev/MoreBees.git")
            url.set("https://github.com/Traqueur-dev/MoreBees")
        }
        issueManagement {
            system.set("GitHub")
            url.set("https://github.com/Traqueur-dev/MoreBees/issues")
        }
    }
}
