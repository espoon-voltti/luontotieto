// SPDX-FileCopyrightText: 2023-2024 City of Espoo
//
// SPDX-License-Identifier: LGPL-2.1-or-later

import com.ncorti.ktfmt.gradle.tasks.KtfmtFormatTask
import org.jetbrains.kotlin.gradle.dsl.JvmTarget
import org.jetbrains.kotlin.gradle.tasks.KotlinCompile
import org.springframework.boot.gradle.tasks.bundling.BootJar

plugins {
    alias(libs.plugins.spring.boot)
    alias(libs.plugins.spring.dependency.management)
    alias(libs.plugins.kotlin.jvm)
    alias(libs.plugins.kotlin.spring)
    alias(libs.plugins.flyway)
    alias(libs.plugins.ktfmt)
    alias(libs.plugins.ktlint.gradle)
    alias(libs.plugins.owasp)

    idea
}

java { sourceCompatibility = JavaVersion.VERSION_25 }

repositories {
    maven { url = uri("https://repo.osgeo.org/repository/release/") }
    mavenCentral()
}

sourceSets {
    register("e2eTest") {
        compileClasspath += main.get().output + test.get().output
        runtimeClasspath += main.get().output + test.get().output
    }
}

val e2eTestImplementation: Configuration by configurations.getting {
    extendsFrom(configurations.testImplementation.get())
}

configurations["e2eTestRuntimeOnly"].extendsFrom(configurations.testRuntimeOnly.get())

idea { module { testSources = testSources + sourceSets["e2eTest"].kotlin.sourceDirectories } }

ktfmt { kotlinLangStyle() }

ktlint { version.set(libs.versions.ktlint.asProvider().get()) }

// ktfmt 0.64 builds against kotlin-compiler-embeddable 2.3.20 and ktlint 1.4.1 against 2.0.21.
// The Kotlin plugin aligns both to the project's version, and the intellij-core they bundle cannot
// initialise against 2.4.20: "Extensions storage is not registered". Only the formatter classpaths
// are pinned, so the compiler used to build the service is unaffected.
// Remove once ktfmt-gradle and ktlint ship releases supporting it.
configurations
    .matching { it.name == "ktfmt" || it.name.startsWith("ktlint") }
    .configureEach {
        resolutionStrategy.eachDependency {
            if (
                requested.group == "org.jetbrains.kotlin" &&
                    requested.name == "kotlin-compiler-embeddable"
            ) {
                useVersion("2.4.10")
            }
        }
    }

// cve fixes above the Spring Boot BOM; drop each once Boot manages a higher version
extra["tomcat.version"] = "11.0.25" // 10 CVEs, 4 critical, worst CVE-2026-65182

extra["jackson-2-bom.version"] = libs.versions.jackson.get() // CVE-2026-54515 (5.3)

extra["netty.version"] = "4.2.19.Final" // CVE-2026-89044

dependencies {
    api(kotlin("stdlib"))
    implementation("org.jetbrains.kotlin:kotlin-reflect")

    // cve fixes
    api(libs.snakeyaml)
    api(libs.sqlite.jdbc)
    api(libs.commons.jxpath)
    api(libs.eclipse.emf.ecore.xmi)

    // CVE-2026-85532, CVE-2026-87830, CVE-2026-88920, CVE-2026-89238, CVE-2026-92121,
    // CVE-2026-92899, CVE-2026-95616
    implementation(libs.wss4j.ws.security.common) { exclude("org.opensaml") }
    implementation(libs.wss4j.ws.security.dom) { exclude("org.opensaml") }

    // Bouncy Castle 1.82 from wss4j: GHSA-574f-3g2m-x479, GHSA-9pwp-9qqc-pr26,
    // GHSA-p93r-85wp-75v3, GHSA-qp49-qgx5-5m26, GHSA-c3fc-8qff-9hwx
    implementation(libs.bouncycastle.bcpkix)
    implementation(libs.bouncycastle.bcutil)

    api("org.springframework.boot:spring-boot-starter")
    implementation("org.springframework.boot:spring-boot-starter-data-jdbc")
    implementation("org.springframework.boot:spring-boot-starter-webmvc")
    implementation("org.springframework.boot:spring-boot-starter-actuator")
    annotationProcessor("org.springframework.boot:spring-boot-configuration-processor")
    implementation("org.springframework.ws:spring-ws-security") { exclude("org.opensaml") }

    implementation(libs.httpclient)

    implementation(libs.geotools.geopkg)
    implementation(libs.geotools.epsg.hsql)

    implementation(libs.hikaricp)
    implementation(libs.flyway.core)
    implementation(libs.flyway.database.postgresql)
    implementation(libs.postgresql)
    api(platform(libs.jdbi.bom))
    implementation("org.jdbi:jdbi3-core")
    implementation("org.jdbi:jdbi3-jackson2")
    implementation("org.jdbi:jdbi3-kotlin")
    implementation("org.jdbi:jdbi3-postgres")

    implementation(libs.fuel)
    implementation(libs.fuel.jackson)

    api(platform(libs.jackson.bom))
    implementation("com.fasterxml.jackson.core:jackson-core")
    implementation("com.fasterxml.jackson.core:jackson-databind")
    implementation("com.fasterxml.jackson.datatype:jackson-datatype-jsr310")
    implementation("com.fasterxml.jackson.module:jackson-module-kotlin")

    api(platform(libs.aws.bom))
    implementation("software.amazon.awssdk:s3")
    implementation("software.amazon.awssdk:ses")

    implementation(libs.tika.core)

    implementation(libs.java.jwt)

    implementation(libs.logstash.logback.encoder)
    implementation(libs.logback.access)
    implementation(libs.kotlin.logging)

    testImplementation(kotlin("test"))
    testImplementation(kotlin("test-junit5"))
    api(platform(libs.junit.bom))
    testImplementation("org.junit.jupiter:junit-jupiter")
    testImplementation("org.springframework.boot:spring-boot-starter-test")
    testImplementation(libs.playwright)

    implementation(libs.bouncycastle.bcprov)

    api(libs.jsoup)

    implementation(libs.unbescape)

    implementation(libs.okhttp)

    implementation(libs.commons.lang3)
}

tasks.withType<KotlinCompile> {
    compilerOptions {
        freeCompilerArgs = listOf("-Xjsr305=strict")
        jvmTarget = JvmTarget.JVM_25
    }
}

tasks.withType<Test> {
    useJUnitPlatform()
    testClassesDirs = sourceSets["test"].output.classesDirs
    classpath = sourceSets["test"].runtimeClasspath
    outputs.upToDateWhen { false }
}

tasks.getByName<Jar>("jar") { archiveClassifier.set("") }

tasks.getByName<BootJar>("bootJar") { archiveClassifier.set("boot") }

tasks.register("resolveDependencies") {
    description = "Resolves all dependencies"
    doLast {
        configurations
            .matching { it.isCanBeResolved }
            .map {
                val files = it.resolve()
                it.name to files.size
            }
            .groupBy({ (_, count) -> count }) { (name, _) -> name }
            .forEach { (count, names) ->
                println(
                    "Resolved $count dependency files for configurations: ${names.joinToString(", ")}"
                )
            }
    }
}

tasks {
    bootRun { systemProperty("spring.profiles.active", "local") }

    register<KtfmtFormatTask>("ktfmtPrecommit") {
        source = project.fileTree(rootDir)
        include("**/*.kt")
    }

    register("e2eTestDeps", JavaExec::class) {
        group = "build"
        classpath = sourceSets["e2eTest"].runtimeClasspath
        mainClass = "com.microsoft.playwright.CLI"
        args("install-deps")
    }

    register("e2eTest", Test::class) {
        systemProperty("spring.profiles.active", "e2etest")
        useJUnitPlatform()
        group = "verification"
        testClassesDirs = sourceSets["e2eTest"].output.classesDirs
        classpath = sourceSets["e2eTest"].runtimeClasspath
        shouldRunAfter("test")
        outputs.upToDateWhen { false }
    }

    dependencyCheck {
        failBuildOnCVSS = 0.0f
        // In CI, use only the prebuilt nightly NVD cache mounted by owasp-cache-get
        // and never fetch updates at analyze time. Locally keep autoUpdate on so a
        // dev run can populate/refresh its own database.
        autoUpdate = System.getenv("CI") != "true"
        analyzers.apply {
            assemblyEnabled = false
            centralEnabled = false
            nodeAudit.apply { enabled = false }
            nodePackage.apply { enabled = false }
            nuspecEnabled = false
            ossIndex.apply { enabled = false }
        }
        nvd.apply { apiKey = System.getenv("NVD_API_KEY") }
        suppressionFile = "$projectDir/owasp-suppressions.xml"
    }
}
