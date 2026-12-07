plugins {
    kotlin("jvm") version "2.4.21"
    kotlin("plugin.serialization") version "2.4.21"
    application
    id("org.jlleitschuh.gradle.ktlint") version "14.2.0"
}

group = "com.marketbrief"
version = "0.1.0-SNAPSHOT"

repositories {
    mavenCentral()
}

val ktorVersion = "3.6.0"
val langchain4jVersion = "1.23.0"

dependencies {
    implementation(platform("dev.langchain4j:langchain4j-bom:$langchain4jVersion"))
    implementation("dev.langchain4j:langchain4j-core")
    implementation("dev.langchain4j:langchain4j-open-ai")
    implementation("com.charleskorn.kaml:kaml:0.104.0")
    implementation("org.jsoup:jsoup:1.20.1")
    implementation("de.jollyday:jollyday:0.5.10")
    implementation("javax.xml.bind:jaxb-api:2.4.0-b180830.0359")
    runtimeOnly("org.glassfish.jaxb:jaxb-runtime:2.4.0-b180830.0438")

    implementation("io.ktor:ktor-server-core:$ktorVersion")
    implementation("io.ktor:ktor-server-netty:$ktorVersion")
    implementation("io.ktor:ktor-server-content-negotiation:$ktorVersion")
    implementation("io.ktor:ktor-serialization-kotlinx-json:$ktorVersion")
    implementation("io.ktor:ktor-client-core:$ktorVersion")
    implementation("io.ktor:ktor-client-cio:$ktorVersion")
    implementation("org.jetbrains.kotlinx:kotlinx-serialization-json:1.12.0")
    implementation("org.jetbrains.kotlinx:kotlinx-coroutines-core:1.11.0")
    implementation("org.jetbrains.kotlinx:kotlinx-html-jvm:0.12.0")
    implementation("org.slf4j:slf4j-api:2.0.19")
    implementation("ch.qos.logback:logback-classic:1.6.5")

    testImplementation(kotlin("test"))
    testImplementation("org.jetbrains.kotlinx:kotlinx-coroutines-test:1.11.0")
    testImplementation("org.junit.jupiter:junit-jupiter:5.10.1")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher:1.10.1")
    testImplementation("io.ktor:ktor-server-test-host:$ktorVersion")
    testImplementation("io.ktor:ktor-client-mock:$ktorVersion")
}

kotlin {
    jvmToolchain(25)
    compilerOptions {
        allWarningsAsErrors.set(true)
    }
}

application {
    mainClass.set("com.marketbrief.ApplicationKt")
}

tasks.test {
    useJUnitPlatform {
        if (providers.gradleProperty("goldReviewOnly").isPresent) {
            includeTags("gold-review")
        } else {
            excludeTags("live", "gold-review")
        }
    }
    testLogging {
        showStandardStreams = providers.gradleProperty("goldReviewOnly").isPresent
    }
}

tasks.register<Test>("liveTest") {
    group = "verification"
    description = "Runs opt-in live tests against the configured LLM provider (needs credentials)."
    testClassesDirs = files(layout.buildDirectory.dir("classes/kotlin/test"))
    classpath = sourceSets["test"].runtimeClasspath
    useJUnitPlatform {
        includeTags("live")
    }
    testLogging {
        showStandardStreams = true
    }
}

ktlint {
    version.set("1.8.0")
}
