plugins {
    id("java")
    id("com.gradleup.shadow") version "9.4.3"
}

group = "com.inferris"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
    maven {
        name = "papermc"
        url = uri("https://repo.papermc.io/repository/maven-public/")
    }
}

dependencies {
    implementation(project(":common"))

    compileOnly("io.papermc.paper:paper-api:26.1.2.build.+")

    implementation("com.google.inject:guice:7.0.0")
    implementation("com.github.ben-manes.caffeine:caffeine:3.2.4")

    testImplementation("io.papermc.paper:paper-api:26.1.2.build.+")
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

tasks {
    shadowJar {
        archiveBaseName.set("inferris-paper")
        archiveClassifier.set("")
    }

    val copyToLobbyPlugins by registering(Copy::class) {
        dependsOn(shadowJar)

        from(shadowJar.flatMap { it.archiveFile })
        into(layout.projectDirectory.dir("../../mc/servers/lobby/plugins"))
    }

    build {
        dependsOn(shadowJar)
        finalizedBy(copyToLobbyPlugins)
    }

    processResources {
        val props = mapOf(
            "version" to project.version
        )

        inputs.properties(props)

        filesMatching("plugin.yml") {
            expand(props)
        }
    }
}
