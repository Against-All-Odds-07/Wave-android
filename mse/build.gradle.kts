@file:Suppress("UnstableApiUsage")

import org.jetbrains.kotlin.gradle.dsl.JvmTarget

plugins {
    kotlin("multiplatform")
    id("com.android.kotlin.multiplatform.library")
}

val mseNativeSrc = projectDir.resolve("native")
val production = isProductionBuild()
val productionC = if (production) "1" else "0"

kotlin {
    targets.all {
        compilations.all {
            compileTaskProvider.configure {
                compilerOptions { freeCompilerArgs.add("-Xexpect-actual-classes") }
            }
        }
    }
    sourceSets.all { languageSettings.optIn("kotlin.ExperimentalMultiplatform") }

    android {
        namespace = "io.ymusic.mse"
        compileSdk = Versions.compileSdk
        minSdk = Versions.minSdk
        compilerOptions { jvmTarget.set(JvmTarget.JVM_17) }
        packaging { jniLibs { useLegacyPackaging = true } }
    }

    applyDefaultHierarchyTemplate()

    sourceSets {
        val commonMain by getting {
            dependencies {
                api(project(":kmpCommon"))
                api(Libs.Kotlinx.coroutinesCore)
            }
        }

        androidMain.dependencies {
            implementation(Libs.Media3.exoplayer)
        }
    }
}

val ffmpegBuildDir = (rootProject.projectDir.parentFile.resolve("ffmpeg-build")).takeIf { it.isDirectory }
val mseAndroidAbis = FfmpegBuild.ANDROID_ABIS
val ndkDir: File? = AndroidNdk.findNdk(project)
val cmakeTools = AndroidNdk.findCmakeAndNinja(project)
val stageAndroidJni by tasks.registering {
    val jniLibsDir = projectDir.resolve("src/androidMain/jniLibs")
    inputs.dir(mseNativeSrc)
    inputs.property("production", productionC)
    outputs.dir(jniLibsDir)
    onlyIf {
        ffmpegBuildDir != null && mseAndroidAbis.any { File(ffmpegBuildDir, "out/android-$it/include").isDirectory }
    }
    doLast {
        val ndk = ndkDir ?: error("Android NDK not found (set ANDROID_HOME with an installed NDK)")
        val toolchain = File(ndk, "build/cmake/android.toolchain.cmake")
        val root = ffmpegBuildDir ?: error("ffmpeg-build not found next to wave")
        val (cmake, ninja) = cmakeTools
        val sharedMissing = mseAndroidAbis.filter { abi ->
            val prefix = File(root, "out/android-$abi")
            prefix.resolve("include").isDirectory &&
                !prefix.resolve("lib/libavformat.so").isFile
        }
        if (sharedMissing.isNotEmpty()) {
            throw GradleException(
                "ffmpeg-build out/android-{${sharedMissing.joinToString()}} has no shared libavformat.so. " +
                    "Rebuild with scripts/build-android.sh <abi> (--enable-shared). " +
                    "Do not static-link libav into libmseffmpegjni.so.",
            )
        }
        mseAndroidAbis.forEach { abi ->
            val prefix = File(root, "out/android-$abi")
            if (!File(prefix, "lib/libavformat.so").isFile) return@forEach
            val buildDir = layout.buildDirectory.dir("mse-android/$abi").get().asFile
            AndroidNdk.buildAbi(
                cmake,
                ninja,
                toolchain,
                mseNativeSrc,
                buildDir,
                abi,
                Versions.minSdk,
                extraArgs = listOf(
                    "-DFFMPEG_ROOT=${prefix.absolutePath}",
                    "-DPRODUCTION=$productionC",
                ),
            )
            val so = File(buildDir, "libmseffmpegjni.so")
            val destDir = File(jniLibsDir, abi)
            destDir.mkdirs()
            so.copyTo(File(destDir, "libmseffmpegjni.so"), overwrite = true)
            File(prefix, "lib").listFiles()?.forEach { f ->
                if (f.name.endsWith(".so") && (f.name.startsWith("libav") || f.name.startsWith("libsw"))) {
                    f.copyTo(File(destDir, f.name), overwrite = true)
                }
            }
        }
    }
}
tasks.matching {
    it.name.matches(Regex("merge.*JniLibFolders"))
}.configureEach { dependsOn(stageAndroidJni) }
