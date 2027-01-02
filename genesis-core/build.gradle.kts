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
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310:2.17.2")
    implementation("com.mysql:mysql-connector-j:9.0.0")
    implementation("org.postgresql:postgresql:42.7.3")
    implementation("com.microsoft.sqlserver:mssql-jdbc:12.8.1.jre11")
    implementation("com.oracle.database.jdbc:ojdbc8:23.5.0.24.07")
    implementation("org.eclipse.jgit:org.eclipse.jgit:6.10.0.202406032230-r")
    // Generated Spring MVC source validation
    testImplementation(platform("org.springframework:spring-framework-bom:6.2.1"))
    testImplementation("org.springframework:spring-tx")
    testImplementation("org.springframework:spring-webmvc")
    testImplementation("jakarta.persistence:jakarta.persistence-api:3.1.0")
    testImplementation("org.hibernate.orm:hibernate-core:6.6.5.Final")
    testImplementation("org.thymeleaf:thymeleaf:3.1.3.RELEASE")
    testImplementation("org.thymeleaf:thymeleaf-spring6:3.1.3.RELEASE")
    // Logging
    testImplementation("org.slf4j:slf4j-simple:2.0.12")

    // JGIT
}

tasks.shadowJar {
    archiveBaseName.set("genesis-core")
    archiveClassifier.set("")
    archiveVersion.set("$projectVersion")
}
