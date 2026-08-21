/*
 * Copyright 2017-2025 JetBrains s.r.o. and respective authors and developers.
 * Use of this source code is governed by the Apache 2.0 license that can be found in the LICENCE file.
 */

import kotlinx.io.build.configureJava9ModuleInfoCompilation
import org.jetbrains.kotlin.gradle.ExperimentalKotlinGradlePluginApi
import org.jetbrains.kotlin.gradle.ExperimentalWasmDsl
import org.jetbrains.kotlin.gradle.dsl.KotlinMultiplatformExtension
import org.jetbrains.kotlin.gradle.plugin.KotlinSourceSet
import kotlin.jvm.optionals.getOrNull

plugins {
    kotlin("multiplatform")
    kotlin("plugin.power-assert")
    id("kotlinx-io-clean")
}

kotlin {
    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    compilerOptions {
        allWarningsAsErrors = false
        freeCompilerArgs.add("-Xexpect-actual-classes")
        optIn.addAll(
            "kotlin.io.encoding.ExperimentalEncodingApi",
            "kotlin.ExperimentalStdlibApi",
            "kotlin.contracts.ExperimentalContracts",
            "kotlinx.cinterop.ExperimentalForeignApi"
        )
    }

    val versionCatalog: VersionCatalog = project.extensions.getByType<VersionCatalogsExtension>().named("libs")
    jvmToolchain {
        val javaVersion = versionCatalog.findVersion("java").getOrNull()?.requiredVersion
            ?: throw GradleException("Version 'java' is not specified in the version catalog")
        languageVersion = JavaLanguageVersion.of(javaVersion)
    }

    jvm {
        testRuns["test"].executionTask.configure {
            useJUnitPlatform()
        }

        val mrjToolchain = versionCatalog.findVersion("multi.release.toolchain").getOrNull()?.requiredVersion
            ?: throw GradleException("Version 'multi.release.toolchain' is not specified in the version catalog")

        // N.B.: it seems like modules don't work well with "regular" multi-release compilation,
        // so if we need to compile some Kotlin classes for a specific JDK release, a separate compilation is needed.
        configureJava9ModuleInfoCompilation(
            sourceSetName = project.sourceSets.create("java9ModuleInfo") {
                java.srcDir("jvm/module")
            }.name,
            parentCompilation = compilations.getByName("main"),
            moduleName = project.name.replace("-", "."),
            toolchainVersion = JavaLanguageVersion.of(mrjToolchain)
        )
    }

    nativeTargets()

    sourceSets {
        commonTest.dependencies {
            implementation(kotlin("test"))
        }
    }

    explicitApi()
    sourceSets.configureEach {
        configureSourceSet()
    }

    @OptIn(ExperimentalKotlinGradlePluginApi::class)
    applyDefaultHierarchyTemplate {
        common {
            group("native") {
                group("nativeNonApple") {
                    group("unix") {
                        group("ohos")
                    }
                }

                group("nativeNonAndroid") {
                    group("ohos")
                }
            }
        }
    }

    tasks {
        val jvmJar by existing(Jar::class) {
            manifest {
                attributes(
                    "Multi-Release" to true,
                    "Implementation-Vendor" to "JetBrains",
                    "Implementation-Title" to project.name,
                    "Implementation-Version" to project.version,
                )
            }
            from(project.sourceSets["java9ModuleInfo"].output)
        }
    }
}

@OptIn(ExperimentalKotlinGradlePluginApi::class)
powerAssert {
    // assertFails* are not included as p-a does not help with them yet
    val kotlinTestFunctions = listOf(
        "assertTrue", "assertFalse",
        "assertNull", "assertNotNull",
        "assertSame", "assertNotSame",
        "assertEquals", "assertNotEquals",
        "assertIs", "assertIsNot",
        "assertIsOfType", "assertIsNotOfType",
        "assertContains",
        "assertContentEquals",
        "expect"
    ).map { "kotlin.test.$it"}

    functions.addAll(kotlinTestFunctions)
}

fun KotlinSourceSet.configureSourceSet() {
    val srcDir = if (name.endsWith("Main")) "src" else "test"
    val platform = name.dropLast(4)
    kotlin.srcDir("$platform/$srcDir")
    if (name == "jvmMain") {
        resources.srcDir("$platform/resources")
    } else if (name == "jvmTest") {
        resources.srcDir("$platform/test-resources")
    }
    languageSettings {
        progressiveMode = true
    }
}

private fun KotlinMultiplatformExtension.nativeTargets() {
    ohosArm64()
}


