val versions = rootProject.extra["versions"] as Map<*, *>
val projectVersion = rootProject.version

plugins {
    id("com.gradleup.shadow")
}

dependencies {
    // Runtime dependencies
    implementation("org.jline:jline:3.27.1")
    implementation("com.formdev:flatlaf:3.5.2")
    implementation("com.fasterxml.jackson.core:jackson-core:${versions["jackson"]}")
    implementation("com.fasterxml.jackson.core:jackson-databind:${versions["jackson"]}")
    implementation("com.fasterxml.jackson.dataformat:jackson-dataformat-yaml:${versions["jackson"]}")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:${versions["jackson"]}")
    implementation("com.mysql:mysql-connector-j:9.0.0")
    constraints {
        // Transitive du pilote MySQL (N-27).
        implementation("com.google.protobuf:protobuf-java:4.27.5")
    }
    implementation("org.postgresql:postgresql:42.7.12")
    implementation("com.microsoft.sqlserver:mssql-jdbc:12.8.2.jre11")
    implementation("com.oracle.database.jdbc:ojdbc8:23.5.0.24.07")
    implementation("org.eclipse.jgit:org.eclipse.jgit:6.10.1.202505221210-r")

    // Logging
    testImplementation("org.slf4j:slf4j-simple:2.0.12")

    // JGIT
}

tasks.shadowJar {
    archiveBaseName.set("genesis-core")
    archiveClassifier.set("")
    archiveVersion.set("$projectVersion")
}
