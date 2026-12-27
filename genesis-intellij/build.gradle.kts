val projectVersion = rootProject.version

// Versions corrigées des dépendances transitives du plugin Gradle IntelliJ (N-27).
buildscript {
    dependencies {
        constraints {
            classpath("com.fasterxml.jackson.core:jackson-databind:2.21.7")
            classpath("io.undertow:undertow-core:2.3.27.Final")
            classpath("org.jsoup:jsoup:1.23.2")
        }
    }
}

plugins {
    id("org.jetbrains.intellij.platform") version "2.16.0"
}

repositories {
    mavenCentral()
    intellijPlatform {
        defaultRepositories()
    }
}

dependencies {
    implementation(project(":genesis-core"))
    implementation("com.fifesoft:rsyntaxtextarea:3.3.3")

    intellijPlatform {
        intellijIdeaUltimate("2026.1.3")
        testBundledModule("com.intellij.modules.ultimate")
    }
}

intellijPlatform {
    pluginConfiguration {
        id.set("org.labs.genesis")
        name.set("Genesis")
        
        ideaVersion {
            sinceBuild.set("251")
            untilBuild.set("262.*")
        }
    }
    
    signing {
        certificateChain.set(System.getenv("CERTIFICATE_CHAIN"))
        privateKey.set(System.getenv("PRIVATE_KEY"))
        password.set(System.getenv("PRIVATE_KEY_PASSWORD"))
    }

    publishing {
        token.set(System.getenv("PUBLISH_TOKEN"))
    }

    // Vérifie le plugin contre l'IDE de compilation, déjà téléchargé.
    // Les bornes sinceBuild / untilBuild seront couvertes par PR-40b.
    pluginVerification {
        ides {
            current()
        }
    }
}

tasks {
    buildSearchableOptions {
        enabled = false
    }
}
