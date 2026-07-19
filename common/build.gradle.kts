plugins {
    id("java")
    id("org.openapi.generator") version "7.23.0"
    id("com.gradleup.shadow") version "9.4.3"
}

group = "com.inferris"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

dependencies {
    implementation("com.squareup.retrofit2:retrofit:3.0.0")
    implementation("com.squareup.retrofit2:converter-scalars:3.0.0")
    implementation("com.squareup.retrofit2:converter-gson:3.0.0")
    implementation("com.google.code.gson:gson:2.11.0")
    implementation("io.gsonfire:gson-fire:1.9.0")
    implementation("com.squareup.okhttp3:logging-interceptor:5.0.0-alpha.14")
    implementation("com.github.ben-manes.caffeine:caffeine:3.2.4")
    implementation("redis.clients:jedis:5.2.0")
    implementation("org.apache.oltu.oauth2:org.apache.oltu.oauth2.client:1.0.1")
    implementation("io.swagger.core.v3:swagger-annotations:2.2.22")
    implementation("com.google.code.findbugs:jsr305:3.0.2")
    implementation("javax.annotation:javax.annotation-api:1.3.2")

    testImplementation(platform("org.junit:junit-bom:5.10.0"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

val authoritativeOpenApiDirectory =
    layout.projectDirectory.dir("../../inferris-api")

val localOpenApiDirectory =
    layout.projectDirectory.dir("src/main/openapi")

val syncAuthoritativeOpenApiSpecs by tasks.registering(Copy::class) {
    group = "openapi"
    description = "Copies the authoritative OpenAPI specifications from inferris-api."

    val authoritativeYaml =
        authoritativeOpenApiDirectory.file("openapi.yaml").asFile

    val authoritativeJson =
        authoritativeOpenApiDirectory.file("openapi.json").asFile

    doFirst {
        check(authoritativeYaml.isFile) {
            "Authoritative OpenAPI YAML was not found at: ${authoritativeYaml.absolutePath}"
        }

        check(authoritativeJson.isFile) {
            "Authoritative OpenAPI JSON was not found at: ${authoritativeJson.absolutePath}"
        }
    }

    from(authoritativeYaml) {
        rename { "api.yaml" }
    }

    from(authoritativeJson) {
        rename { "api.json" }
    }

    into(localOpenApiDirectory)
}

openApiGenerate {
    generatorName.set("java")
    library.set("retrofit2")

    inputSpec.set(
        layout.projectDirectory
            .file("src/main/openapi/api.yaml")
            .asFile
            .path
    )

    outputDir.set(
        layout.buildDirectory
            .dir("generated/openapi")
            .get()
            .asFile
            .path
    )

    apiPackage.set("com.inferris.common.rest.generated.api")
    modelPackage.set("com.inferris.common.rest.generated.dto")
    invokerPackage.set("com.inferris.common.rest.generated.client")

    configOptions.set(
        mapOf(
            "dateLibrary" to "java8",
            "serializationLibrary" to "gson",
            "hideGenerationTimestamp" to "true",
            "useRuntimeException" to "true",
            "useOneOfInterfaces" to "true",
            "openApiNullable" to "false"
        )
    )

    schemaMappings.set(
        mapOf(
            "ApiErrorEnvelopeError" to "Object"
        )
    )

    generateApiDocumentation.set(false)
    generateApiTests.set(false)
    generateModelDocumentation.set(false)
    generateModelTests.set(false)
}

sourceSets {
    main {
        java {
            srcDir(layout.buildDirectory.dir("generated/openapi/src/main/java"))
        }
    }
}

tasks.named("openApiGenerate") {
    dependsOn(syncAuthoritativeOpenApiSpecs)
}

tasks.named("compileJava") {
    dependsOn(tasks.named("openApiGenerate"))
}

tasks.test {
    useJUnitPlatform()
}
