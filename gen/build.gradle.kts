plugins {
    id("java")
    id("org.openapi.generator") version "7.23.0"
}

group = "com.inferris"
version = "1.0-SNAPSHOT"

repositories {
    mavenCentral()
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
            "AddModerationCaseActor201Response" to "ApiEnvelope<ModCaseActorResponse>",
            "AssignPlayerBadge201Response" to "ApiEnvelope<PlayerBadgeAssignmentResponse>",
            "AssignPlayerNickname201Response" to "ApiEnvelope<PlayerNicknameResponse>",
            "ApiErrorEnvelope" to "ApiErrorEnvelope",
            "ApiErrorEnvelopeError" to "ApiErrorEnvelope.ErrorBody",
            "CreateChatMessage202Response" to "ApiEnvelope<ChatMessageResponse>",
            "CreateModerationCase201Response" to "ApiEnvelope<ModCaseResponse>",
            "CreatePermissionNode201Response" to "ApiEnvelope<PermissionNodeResponse>",
            "CreatePlayer201Response" to "ApiEnvelope<PlayerResponse>",
            "CreatePunishment201Response" to "ApiEnvelope<PunishmentResponse>",
            "CreateReport201Response" to "ApiEnvelope<ReportResponse>",
            "CreateReportComment201Response" to "ApiEnvelope<ReportCommentResponse>",
            "CreateServer200Response" to "ApiEnvelope<ServerResponse>",
            "EncodePlayerFlags200Response" to "ApiEnvelope<PlayerFlagBitmaskResponse>",
            "GetActorByPlayerId200Response" to "ApiEnvelope<ActorResponse>",
            "GetCurrentArgusUser200Response" to "ApiEnvelope<AuthUserResponse>",
            "GetPermissionRule200Response" to "ApiEnvelope<PermissionRuleResponse>",
            "GetPlayerProfile200Response" to "ApiEnvelope<PlayerProfileResponse>",
            "GetServerAccessPolicy200Response" to "ApiEnvelope<AccessResponse>",
            "GetServerLockdown200Response" to "ApiEnvelope<LockdownResponse>",
            "ListBadges200Response" to "ApiListEnvelope<BadgeResponse>",
            "ListChatMessages200Response" to "ApiListEnvelope<ChatMessageResponse>",
            "ListGroups200Response" to "ApiListEnvelope<GroupResponse>",
            "ListModerationCaseActors200Response" to "ApiListEnvelope<ModCaseActorResponse>",
            "ListModerationCases200Response" to "ApiListEnvelope<ModCaseResponse>",
            "ListPermissionNodes200Response" to "ApiListEnvelope<PermissionNodeResponse>",
            "ListPermissionRules200Response" to "ApiListEnvelope<PermissionRuleResponse>",
            "ListPlayerBadgeAssignments200Response" to "ApiListEnvelope<PlayerBadgeAssignmentResponse>",
            "ListPlayerFlagDefinitions200Response" to "ApiListEnvelope<PlayerFlagDefinitionResponse>",
            "ListPlayerNicknameHistory200Response" to "ApiListEnvelope<PlayerNicknameResponse>",
            "ListPlayers200Response" to "ApiListEnvelope<PlayerSummaryResponse>",
            "ListPunishments200Response" to "ApiListEnvelope<PunishmentResponse>",
            "ListRanks200Response" to "ApiListEnvelope<RankResponse>",
            "ListReportComments200Response" to "ApiListEnvelope<ReportCommentResponse>",
            "ListReports200Response" to "ApiListEnvelope<ReportResponse>",
            "ListServers200Response" to "ApiListEnvelope<ServerResponse>",
            "LogIn201Response" to "ApiEnvelope<AuthTokenResponse>",
            "RefreshServerHeartbeatAndOnlineMinecraftSessions200Response" to "ApiEnvelope<ServerHeartbeatResponse>",
            "ReplacePlayerRankAssignment200Response" to "ApiEnvelope<PlayerRankAssignmentResponse>",
            "StartMinecraftPlayerSession201Response" to "ApiEnvelope<PlayerSessionResponse>"
        )
    )

    importMappings.set(
        mapOf(
            "ApiEnvelope" to "com.inferris.generated.client.ApiEnvelope",
            "ApiErrorEnvelope" to "com.inferris.generated.client.ApiErrorEnvelope",
            "ApiErrorEnvelopeError" to "com.inferris.generated.client.ApiErrorEnvelope.ErrorBody",
            "ApiListEnvelope" to "com.inferris.generated.client.ApiListEnvelope"
        )
    )

    openapiGeneratorIgnoreList.set(
        listOf(
            "src/main/java/com/inferris/generated/dto/ApiErrorEnvelopeError.java"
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

tasks.named("compileJava") {
    dependsOn(tasks.named("openApiGenerate"))
}

tasks.test {
    useJUnitPlatform()
}
