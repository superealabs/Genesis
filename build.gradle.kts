// Versions corrigées des dépendances transitives du plugin Shadow (N-27).
buildscript {
    dependencies {
        constraints {
            classpath("org.apache.logging.log4j:log4j-core:2.25.5")
            classpath("org.apache.logging.log4j:log4j-api:2.25.5")
            classpath("org.codehaus.plexus:plexus-utils:4.0.3")
        }
    }
}

plugins {
    id("java")
    id("com.gradleup.shadow") version "8.3.5" apply false
}

group = "org.labs"
version = "0.0.1"

extra["versions"] = mapOf(
    "junit" to "5.10.3",
    "lombok" to "1.18.36",
    "jackson" to "2.18.11",
    "intellijPlugin" to "1.17.4",
    "javaparser" to "3.25.4"
)

subprojects {
    apply(plugin = "java")

    repositories {
        mavenCentral()
    }

    java {
        toolchain {
            languageVersion.set(JavaLanguageVersion.of(21))
        }
    }

    val versions = rootProject.extra["versions"] as Map<*, *>

    dependencies {
        // Lombok
        compileOnly("org.projectlombok:lombok:${versions["lombok"]}")
        annotationProcessor("org.projectlombok:lombok:${versions["lombok"]}")

        implementation("org.jetbrains:annotations:24.0.1")
        implementation("com.github.javaparser:javaparser-core:${versions["javaparser"]}")


        // Testing
        testImplementation(platform("org.junit:junit-bom:${versions["junit"]}"))
        testImplementation("org.junit.jupiter:junit-jupiter")
        testImplementation("org.mockito:mockito-core:5.11.0")
        testImplementation("org.assertj:assertj-core:3.27.7")
        // JUnit Platform has its own version scheme; let the JUnit BOM align it with Jupiter.
        testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    }

    tasks {
        test {
            useJUnitPlatform()
        }
    }
}
