plugins {
    id("com.android.application") apply false
    id("com.android.library") apply false
    kotlin("android") apply false
    kotlin("multiplatform") apply false
    kotlin("plugin.compose") version Versions.kotlin apply false
    kotlin("plugin.serialization") version Versions.kotlin apply false
    id("org.jetbrains.compose") version Versions.composeMultiplatform apply false
    id("com.diffplug.spotless") version "8.8.0"
}

subprojects {
    installDebugBuildFlag()
    tasks.withType<org.jetbrains.kotlin.gradle.targets.jvm.tasks.KotlinJvmTest>().configureEach {
        useJUnitPlatform()
        systemProperty("junit.jupiter.execution.timeout.default", "30 s")
        systemProperty("junit.jupiter.execution.timeout.thread.mode.default", "SEPARATE_THREAD")
        systemProperty("kotlinx.coroutines.test.default_timeout", "30s")
        filter {
            isFailOnNoMatchingTests = false
        }
    }
}

spotless {
    kotlin {
        target("**/src/**/*.kt")
        // vendored / generated / foreign trees stay untouched
        targetExclude("**/build/**", "YMusicLegacy/**", "temp/**", "**/publicsuffix/PslDafsa.kt")
        // Spotless does not discover .editorconfig on its own — without the explicit path ktlint
        // runs on ktlint_official defaults and restructures code the config deliberately protects.
        ktlint("1.5.0").setEditorConfigPath("$rootDir/.editorconfig")
    }
    kotlinGradle {
        target("*.gradle.kts", "*/*.gradle.kts", "buildSrc/*.gradle.kts")
        ktlint("1.5.0").setEditorConfigPath("$rootDir/.editorconfig")
    }
}

// ---- ffmpeg packs from the sibling ffmpeg-build (see buildSrc/FfmpegBuild.kt) -----------------
fun Project.registerFfmpegSync(name: String, packs: Map<String, String>, dir: File, what: String) =
    tasks.register<SyncFfmpeg>(name) {
        group = "build setup"
        description = "Stage $what from ../ffmpeg-build/out."
        this.packs.set(packs)
        ffmpegBuildRoot.set(FfmpegBuild.root(project).absolutePath)
        packFiles.from(packs.values.map { FfmpegBuild.pack(project, it) })
        outputDir.set(dir)
    }

registerFfmpegSync(
    "syncFfmpegAndroid",
    FfmpegBuild.ANDROID_ABIS.associateWith(FfmpegBuild::androidSlug),
    FfmpegBuild.androidDir(project),
    "the per-ABI ffmpeg pack the apk ships as lib/<abi>/{libffmpeg.so,libav*.so}",
)

tasks.register("syncFfmpeg") {
    group = "build setup"
    description = "Stage Android ffmpeg packs."
    dependsOn("syncFfmpegAndroid")
}

tasks.register("cleanBuildDir", Delete::class) {
    delete(rootProject.layout.buildDirectory)
}

// Make lifecycle clean task depend on our custom clean
tasks.matching { it.name == "clean" }.configureEach {
    dependsOn("cleanBuildDir")
}

tasks.register("syncEngineJs") {
    dependsOn(
        ":engine-js:closureJs",
        ":engine-js:closurePlayerJs",
        ":androidApp:copyEngineJs",
        ":dynamic-engine:generateEngineJsBundleKt",
        ":dynamic-engine:generateEnginePlayerJsBundleKt",
    )
}
