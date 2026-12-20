plugins {
    java
}

group = "dev.spiralsmp"
version = (findProperty("pluginVersion") as String?) ?: "1.0.0"
description = "Make your SMP's fun and easier while still keeping the vanilla feel"

java {
    toolchain.languageVersion.set(JavaLanguageVersion.of(25))
}

repositories {
    maven("https://repo.papermc.io/repository/maven-public/") {
        name = "papermc"
    }
}

dependencies {
    compileOnly("io.papermc.paper:paper-api:26.4.1.build.+")
    testImplementation("io.papermc.paper:paper-api:26.4.1.build.+")
    testImplementation(platform("org.junit:junit-bom:5.11.4"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks {
    withType<JavaCompile> {
        options.encoding = "UTF-8"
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
