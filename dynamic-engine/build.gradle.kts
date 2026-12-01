import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    kotlin("plugin.serialization")
    // AGP KMP plugin (same as :media-store / :kmpFfmpeg) — supplies the `android {}` KMP target.
    id("com.android.kotlin.multiplatform.library")
    // SQLDelight codegen — the cache store indexes its metadata in SQLite (blobs stay on the FS).
    id("app.cash.sqldelight")
}

sqldelight {
    databases {
        create("CacheDatabase") {
            packageName.set("io.ymusic.dynamicengine.db")
            // .sq lives in src/commonMain/sqldelight — one shared schema for every platform.
        }
    }
}

kotlin {
    android {
        namespace = "io.ymusic.dynamicengine"
        compileSdk = Versions.compileSdk
        minSdk = Versions.minSdk
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        val commonMain by getting {
            dependencies {
                implementation(project(":quickjs"))
                api(project(":kmpHttp:core"))
                api(project(":kmpCommon"))
                api(project(":projectCommon"))
                api(project(":settings"))
                api(project(":mse"))
                api(Libs.Kotlinx.serializationJson)
                api(Libs.Okio.core)
                api(Libs.SqlDelight.runtime)
                implementation(project(":kmpHttp:json"))
                implementation(Libs.Kotlinx.coroutinesCore)
            }
        }

        androidMain.dependencies {
            implementation(Libs.SqlDelight.androidDriver)
        }

        val commonTest by getting {
            dependencies {
                implementation(kotlin("test"))
                implementation(Libs.Kotlinx.coroutinesTest)
                implementation(project(":kmpHttp:testing"))
            }
        }
    }
}

// The :engine-js bundles, embedded as consts: ENGINE_JS (scrape), PLAYER_JS (MSE player),
// ENGINE_TEST_JS (both + fixtures) for tests.
fun embedBundle(configName: String, projectConfig: String, constName: String, ktFile: String, sourceSet: String, version: Long) {
    val config = configurations.create(configName) {
        isCanBeConsumed = false
        isCanBeResolved = true
    }
    dependencies { config(project(":engine-js", projectConfig)) }
    val ktDir = layout.buildDirectory.dir("generated/" + configName)
    val taskName = "generate" + configName.replaceFirstChar { it.uppercase() } + "Kt"
    val task = tasks.register(taskName) {
        inputs.files(config)
        inputs.property("backendVersion", version)
        outputs.dir(ktDir)
        doLast {
            val bundle = config.singleFile.readText()
            check(bundle.isNotBlank()) { "engine-js produced an empty bundle for " + configName }
            fun escape(s: String) = s
                .replace("\\", "\\\\").replace("\"", "\\\"")
                .replace("${'$'}", "${'$'}{'${'$'}'}").replace("\n", "\\n").replace("\t", "\\t")
            // A JVM string constant is capped at 65535 UTF-8 BYTES, and the bundle passed that —
            // so it ships as chunks concatenated at class-init. Chunks are cut on char boundaries
            // that never split a surrogate pair, and sized in bytes for the worst-case encoding.
            val chunks = mutableListOf<String>()
            var start = 0
            while (start < bundle.length) {
                var end = minOf(start + 16_000, bundle.length)
                if (end < bundle.length && bundle[end - 1].isHighSurrogate()) end++
                chunks += bundle.substring(start, end)
                start = end
            }
            val parts = chunks.mapIndexed { i, chunk ->
                "private const val ${constName}_$i: String = \"${escape(chunk)}\""
            }
            val dir = ktDir.get().asFile.resolve("ymusic/dynamicengine/internal").apply { mkdirs() }
            dir.resolve(ktFile).writeText(
                """
                |package io.ymusic.dynamicengine.internal
                |
                |// GENERATED — do not edit. The :engine-js "$projectConfig" artifact, embedded at build time.
                |${parts.joinToString("\n|")}
                |
                |internal val $constName: String = ${chunks.indices.joinToString(" + ") { "${constName}_$it" }}
                |
                |// The bundle's self-declared revision (Versions in buildSrc).
                |internal const val ${constName}_VERSION: Long = ${version}L
                |""".trimMargin(),
            )
        }
    }
    kotlin.sourceSets.getByName(sourceSet).kotlin.srcDir(files(ktDir).builtBy(task))
}

embedBundle("engineJsBundle", "engineJs", "ENGINE_JS", "EngineJsPreamble.kt", "commonMain", Versions.engineJsVersion)
embedBundle("enginePlayerJsBundle", "enginePlayerJs", "PLAYER_JS", "PlayerJsPreamble.kt", "commonMain", Versions.playerJsVersion)
embedBundle("engineTestJsBundle", "engineTestJs", "ENGINE_TEST_JS", "EngineTestJsPreamble.kt", "commonTest", Versions.engineJsVersion)
