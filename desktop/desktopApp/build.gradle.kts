import ai.antigem.build.bridgeVersion
import org.jetbrains.compose.desktop.application.dsl.TargetFormat

plugins {
    kotlin("jvm")
    alias(libs.plugins.kotlin.serialization)
    id("org.jetbrains.kotlin.plugin.compose")
    id("org.jetbrains.compose") version "1.12.2"
}

kotlin {
    jvmToolchain(21)
    sourceSets.named("main") {
        kotlin.srcDir("../../app/src/main/java/ai/antigem/data/remote/core")
        kotlin.srcDir("../../app/src/main/java/ai/antigem/data/remote")
        kotlin.srcDir("../../app/src/main/java/ai/antigem/data/memory")
        kotlin.srcDir("../../app/src/main/java/ai/antigem/ui/agents")
        kotlin.srcDir("../../app/src/main/java/ai/antigem/data/agent")
        kotlin.srcDir("../../app/src/main/java/ai/antigem/data/devicelink")
        kotlin.include(
            "LinkWire.kt", "LinkOwner.kt", "Pairing.kt", "PairingReview.kt", "Nearby.kt", "PeerChannels.kt",
            "LinkedServices.kt", "HostPermissions.kt", "HostPermissionsPage.kt",
            "AgentChatBackend.kt", "ChatSessionStore.kt", "PromptText.kt",
            "queue/QueueFiles.kt", "queue/MessageQueueManager.kt", "queue/QueueLimits.kt",
            "opencode/JsonHelpers.kt", "claude/BridgeUnreachable.kt",
            "codex/CodexBridgeClient.kt", "codex/CodexChatBackend.kt", "codex/CodexProviders.kt",
            "codex/CodexSettings.kt", "codex/CodexTranscript.kt",
            "MemoryPage.kt", "SlashCommandItem.kt", "AgentUninstallInfo.kt",
            "ai/**", "BridgeProtocol.kt", "TransportPolicy.kt", "LocalDirectProxySelector.kt",
            "hubws/HubProtoJson.kt", "hubws/HubProtoSchema.kt", "hubws/HubWebSocket.kt",
            "hubws/WebSocketGrpcClient.kt",
        )
    }
    sourceSets.named("test") {
        resources.srcDir("../../app/src/test/resources")
        val hub = "ai/antigem/data/remote/core/hubws"
        kotlin.srcDir("../../app/src/test/java/$hub")
        kotlin.srcDir("../../app/src/test/java/ai/antigem/domain/model")
        kotlin.srcDir("../../app/src/test/java/ai/antigem/domain/chat")
        kotlin.srcDir("../../app/src/test/java/ai/antigem/data/agent/queue")
        kotlin.srcDir("../../app/src/test/java/ai/antigem/data/devicelink")
        kotlin.include(
            "LinkWireTest.kt", "PairingTest.kt", "NearbyTest.kt", "PeerChannelsTest.kt", "LinkedServicesTest.kt", "HostPermissionsTest.kt",
            "MessageQueueManagerTest.kt", "QueueFilesTest.kt",
            "ai/**", "HubProtoJsonTest.kt", "WireProtocolTest.kt",
            "ChatModelCompatibilityTest.kt", "NumberedLinesTest.kt", "TrajectoryIdleTest.kt",
            "TrajectoryToolExposureTest.kt", "TrajectoryToolImagesTest.kt", "TrajectoryStepTypesTest.kt"
        )
    }
}

val generateBridgeVersion = tasks.register("generateBridgeVersion") {
    val source = rootProject.layout.projectDirectory.file("../version.json")
    val target = layout.buildDirectory.file("generated/compatibility/bridge-version.txt")
    inputs.file(source)
    outputs.file(target)
    doLast { target.get().asFile.writeText(bridgeVersion(source.asFile)) }
}

tasks.processResources { from(generateBridgeVersion) }

dependencies {
    implementation(project(":i18n-core"))
    implementation(project(":wire-proto"))
    implementation(project(":chat-models"))
    implementation(project(":chat-engine"))
    implementation("org.jmdns:jmdns:3.6.5")
    implementation("com.google.zxing:core:3.5.3")
    implementation("com.ibm.icu:icu4j:76.1")
    implementation(compose.desktop.currentOs)
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-swing:${libs.versions.coroutines.get()}")
    implementation(libs.kotlinx.serialization.json)
    implementation("net.java.dev.jna:jna:5.17.0")
    testImplementation(libs.junit)
    testImplementation(libs.kotlinx.coroutines.test)
    testImplementation("com.google.jimfs:jimfs:1.3.0")
    testImplementation("com.squareup.okhttp3:mockwebserver3:5.5.0")
}

// A temporary Go test binary changes on every opt-in cross-language run.
tasks.test {
    inputs.property("deviceLinkFixture", providers.environmentVariable("DL03_GO_TEST").orElse(""))
}

compose.desktop {
    application {
        mainClass = "ai.antigem.desktop.MainKt"
        nativeDistributions {
            targetFormats(TargetFormat.Dmg, TargetFormat.Msi, TargetFormat.Deb)
            packageName = "AntiGem"
            // Development packaging only. Desktop releases will have their own version policy.
            packageVersion = "1.0.0"
            macOS {
                bundleID = "ai.antigem.desktop"
            }
        }
    }
}
