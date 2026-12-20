plugins {
    java
}

group = "dev.spiralsmp"
version = (findProperty("pluginVersion") as String?) ?: "1.0.0"
description = "Make your SMP's fun and easier while still keeping the vanilla feel"

val targetJavaVersion = (findProperty("javaVersion") as String?)?.toInt() ?: 21
val paperApiVersion = (findProperty("paperApiVersion") as String?) ?: "1.20.6-R0.1-SNAPSHOT"

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(targetJavaVersion))
}

repositories {
    maven("https://repo.papermc.io/repository/maven-public/") {
        name = "papermc"
    }
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:$paperApiVersion")
    testImplementation("io.papermc.paper:paper-api:$paperApiVersion")
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks {
    withType<JavaCompile> {
        options.encoding = "UTF-8"
        options.release.set(targetJavaVersion)
    }

    processResources {
        filteringCharset = "UTF-8"
        inputs.property("version", project.version.toString())
        inputs.property("description", project.description ?: "")
        filesMatching("plugin.yml") {
            expand("project" to project)
        }
    }

    test {
        useJUnitPlatform()
    }
}
