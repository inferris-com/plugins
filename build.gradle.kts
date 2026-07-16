plugins {
    id("java")
    id("org.openapi.generator") version "7.23.0"
}

group = "com.inferris"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

allprojects {
    tasks.withType<JavaCompile>().configureEach {
        options.release.set(25)
    }
}

dependencies {
    implementation("com.squareup.retrofit2:retrofit:2.11.0")
    implementation("com.squareup.retrofit2:converter-scalars:2.11.0")
    implementation("com.squareup.retrofit2:converter-gson:2.11.0")
    implementation("com.google.code.gson:gson:2.11.0")
    implementation("com.squareup.okhttp3:okhttp:4.12.0")
    implementation("io.gsonfire:gson-fire:1.9.0")
    implementation("org.apache.oltu.oauth2:org.apache.oltu.oauth2.client:1.0.1")

    // Often needed by generated OpenAPI code, depending on config.
    implementation("io.swagger.core.v3:swagger-annotations:2.2.22")
    implementation("com.google.code.findbugs:jsr305:3.0.2")
    implementation("javax.annotation:javax.annotation-api:1.3.2")

    testImplementation(platform("org.junit:junit-bom:5.10.2"))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

openApiGenerate {
    generatorName.set("java")
    library.set("retrofit2")

    inputSpec.set(layout.projectDirectory.file("src/main/openapi/api.yaml").asFile.path)
    outputDir.set(layout.buildDirectory.dir("generated/openapi").get().asFile.path)
    templateDir.set(layout.projectDirectory.dir("src/main/resources/openapi-templates"))
    ignoreFileOverride.set(layout.projectDirectory.file("src/main/openapi/.openapi-generator-ignore").asFile.path)

    apiPackage.set("com.inferris.generated.api")
    modelPackage.set("com.inferris.generated.dto")
    invokerPackage.set("com.inferris.generated.client")

    configOptions.set(
        mapOf(
            "dateLibrary" to "java8",
            "serializationLibrary" to "gson",
            "hideGenerationTimestamp" to "true",
            "useRuntimeException" to "true",
            "openApiNullable" to "false"
        )
    )

    schemaMappings.set(
        mapOf(
            "AccessEnvelope" to "ApiEnvelope<AccessResponse>",
            "ActorEnvelope" to "ApiEnvelope<ActorResponse>",
            "ApiErrorEnvelope" to "ApiErrorEnvelope",
            "ApiErrorEnvelopeError" to "ApiErrorEnvelope.ErrorBody",
            "ApiErrorEnvelopeErrorIssuesInner" to "ApiErrorEnvelope.Issue",
            "ApiErrorEnvelopeErrorIssuesInnerPathInner" to "Object",
            "AuthTokenEnvelope" to "ApiEnvelope<AuthTokenResponse>",
            "AuthUserEnvelope" to "ApiEnvelope<AuthUserResponse>",
            "BadgeListEnvelope" to "ApiListEnvelope<BadgeResponse>",
            "ChatMessageEnvelope" to "ApiEnvelope<ChatMessageResponse>",
            "ChatMessageListEnvelope" to "ApiListEnvelope<ChatMessageResponse>",
            "GroupListEnvelope" to "ApiListEnvelope<GroupResponse>",
            "GroupListEnvelopeMeta" to "ApiListEnvelope.Meta",
            "LockdownEnvelope" to "ApiEnvelope<LockdownResponse>",
            "ModCaseActorEnvelope" to "ApiEnvelope<ModCaseActorResponse>",
            "ModCaseActorListEnvelope" to "ApiListEnvelope<ModCaseActorResponse>",
            "ModCaseEnvelope" to "ApiEnvelope<ModCaseResponse>",
            "ModCaseListEnvelope" to "ApiListEnvelope<ModCaseResponse>",
            "PermissionNodeEnvelope" to "ApiEnvelope<PermissionNodeResponse>",
            "PermissionNodeListEnvelope" to "ApiListEnvelope<PermissionNodeResponse>",
            "PermissionRuleEnvelope" to "ApiEnvelope<PermissionRuleResponse>",
            "PermissionRuleListEnvelope" to "ApiListEnvelope<PermissionRuleResponse>",
            "PlayerBadgeAssignmentEnvelope" to "ApiEnvelope<PlayerBadgeAssignmentResponse>",
            "PlayerBadgeAssignmentListEnvelope" to "ApiListEnvelope<PlayerBadgeAssignmentResponse>",
            "PlayerEnvelope" to "ApiEnvelope<PlayerResponse>",
            "PlayerFlagBitmaskEnvelope" to "ApiEnvelope<PlayerFlagBitmaskResponse>",
            "PlayerFlagDefinitionListEnvelope" to "ApiListEnvelope<PlayerFlagDefinitionResponse>",
            "PlayerNicknameEnvelope" to "ApiEnvelope<PlayerNicknameResponse>",
            "PlayerNicknameListEnvelope" to "ApiListEnvelope<PlayerNicknameResponse>",
            "PlayerProfileEnvelope" to "ApiEnvelope<PlayerProfileResponse>",
            "PlayerRankAssignmentEnvelope" to "ApiEnvelope<PlayerRankAssignmentResponse>",
            "PlayerSessionEnvelope" to "ApiEnvelope<PlayerSessionResponse>",
            "PlayerSummaryListEnvelope" to "ApiListEnvelope<PlayerSummaryResponse>",
            "PunishmentEnvelope" to "ApiEnvelope<PunishmentResponse>",
            "PunishmentListEnvelope" to "ApiListEnvelope<PunishmentResponse>",
            "RankListEnvelope" to "ApiListEnvelope<RankResponse>",
            "ReportCommentEnvelope" to "ApiEnvelope<ReportCommentResponse>",
            "ReportCommentListEnvelope" to "ApiListEnvelope<ReportCommentResponse>",
            "ReportEnvelope" to "ApiEnvelope<ReportResponse>",
            "ReportListEnvelope" to "ApiListEnvelope<ReportResponse>",
            "ServerEnvelope" to "ApiEnvelope<ServerResponse>",
            "ServerHeartbeatEnvelope" to "ApiEnvelope<ServerHeartbeatResponse>",
            "ServerListEnvelope" to "ApiListEnvelope<ServerResponse>"
        )
    )

    importMappings.set(
        mapOf(
            "ApiEnvelope" to "com.inferris.generated.client.ApiEnvelope",
            "ApiErrorEnvelope" to "com.inferris.generated.client.ApiErrorEnvelope",
            "ApiErrorEnvelopeError" to "com.inferris.generated.client.ApiErrorEnvelope.ErrorBody",
            "ApiErrorEnvelopeErrorIssuesInner" to "com.inferris.generated.client.ApiErrorEnvelope.Issue",
            "ApiListEnvelope" to "com.inferris.generated.client.ApiListEnvelope",
            "GroupListEnvelopeMeta" to "com.inferris.generated.client.ApiListEnvelope.Meta"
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
            setSrcDirs(
                listOf(
                    layout.projectDirectory.dir("src/main/java/com/inferris/generated"),
                    layout.buildDirectory.dir("generated/openapi/src/main/java")
                )
            )
        }
    }
    test {
        java {
            setSrcDirs(emptyList<File>())
        }
    }
}

tasks.named("compileJava") {
    dependsOn(tasks.named("openApiGenerate"))
}

tasks.test {
    useJUnitPlatform()
}
