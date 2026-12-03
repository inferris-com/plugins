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

    compileOnly("com.velocitypowered:velocity-api:3.5.0-SNAPSHOT")
    annotationProcessor("com.velocitypowered:velocity-api:3.5.0-SNAPSHOT")

    implementation("com.google.inject:guice:7.0.0")
    implementation("com.github.ben-manes.caffeine:caffeine:3.2.4")

    testImplementation("com.velocitypowered:velocity-api:3.5.0-SNAPSHOT")
    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.test {
    useJUnitPlatform()
}

tasks {
    shadowJar {
        archiveBaseName.set("inferris-velocity")
        archiveClassifier.set("")
    }

    val copyToProxyPlugins by registering(Copy::class) {
        dependsOn(shadowJar)

        from(shadowJar.flatMap { it.archiveFile })
        into(layout.projectDirectory.dir("../../mc/servers/proxy/plugins"))
    }

    build {
        dependsOn(shadowJar)
        finalizedBy(copyToProxyPlugins)
    }

    processResources {
        val props = mapOf(
            "version" to project.version
        )

        inputs.properties(props)

        filesMatching("velocity-plugin.json") {
            expand(props)
        }
    }
}
