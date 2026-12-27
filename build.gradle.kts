plugins {
    id("java")
    id("com.gradleup.shadow") version "8.3.5" apply false
}

group = "org.labs"
version = "0.0.1"

extra["versions"] = mapOf(
    "junit" to "5.10.3",
    "lombok" to "1.18.36",
    "jackson" to "2.18.1",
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
        // Les tests « local » dépendent d'une base ou de fichiers propres à un poste.
        test {
            useJUnitPlatform { excludeTags("local") }
        }
        register<Test>("localTest") {
            group = "verification"
            description = "Lance à la main les tests liés à un poste (tag « local »)."
            testClassesDirs = sourceSets["test"].output.classesDirs
            classpath = sourceSets["test"].runtimeClasspath
            useJUnitPlatform { includeTags("local") }
        }
    }
}
