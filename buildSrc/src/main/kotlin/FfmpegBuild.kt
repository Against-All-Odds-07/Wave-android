import org.gradle.api.DefaultTask
import org.gradle.api.Project
import org.gradle.api.file.ConfigurableFileCollection
import org.gradle.api.file.DirectoryProperty
import org.gradle.api.provider.MapProperty
import org.gradle.api.provider.Property
import org.gradle.api.tasks.Input
import org.gradle.api.tasks.InputFiles
import org.gradle.api.tasks.OutputDirectory
import org.gradle.api.tasks.PathSensitive
import org.gradle.api.tasks.PathSensitivity
import org.gradle.api.tasks.TaskAction
import java.io.File

/**
 * Where the ffmpeg **pack** comes from: the sibling `ffmpeg-build` checkout's local build,
 * `../ffmpeg-build/out/<slug>/pack`. Nothing is downloaded — a missing pack fails the build with
 * the script that produces it.
 *
 * A pack is a flat directory containing the Android CLI (`libffmpeg.so`) plus the same
 * `libav*` / `libsw*` shared libraries MSE loads. Consumers package them into the APK per ABI
 * under `lib/<abi>/`.
 */
object FfmpegBuild {
    /** The ABIs the apk and the device tests ship; every Android native (quickjs, mse, ffmpeg) is built for each. */
    val ANDROID_ABIS = listOf("armeabi-v7a", "arm64-v8a", "x86", "x86_64")

    fun root(project: Project): File = project.rootProject.projectDir.parentFile.resolve("ffmpeg-build")

    fun androidSlug(abi: String): String = "android-$abi"

    fun androidDir(project: Project): File =
        File(project.rootProject.layout.buildDirectory.get().asFile, "ffmpeg/android")

    fun androidPackDir(project: Project, abi: String): File = File(androidDir(project), abi)

    fun androidCli(project: Project, abi: String): File = File(androidPackDir(project, abi), "libffmpeg.so")

    fun pack(project: Project, slug: String): File = File(root(project), "out/$slug/pack")

    fun buildCommand(slug: String): String = "scripts/build-android.sh ${slug.removePrefix("android-")}"
}

/**
 * Stages sibling `ffmpeg-build/out/<slug>/pack` directories into [outputDir]: each value of [packs]
 * is the slug, each key the subdirectory it lands in (`""` = the output root). A rebuild in
 * ffmpeg-build changes the input files and re-stages.
 */
abstract class SyncFfmpeg : DefaultTask() {
    /** Destination subdirectory → ffmpeg-build slug. */
    @get:Input abstract val packs: MapProperty<String, String>

    @get:Input abstract val ffmpegBuildRoot: Property<String>

    @get:InputFiles
    @get:PathSensitive(PathSensitivity.RELATIVE)
    abstract val packFiles: ConfigurableFileCollection

    @get:OutputDirectory abstract val outputDir: DirectoryProperty

    @TaskAction
    fun sync() {
        val out = outputDir.get().asFile.apply { mkdirs() }
        val root = File(ffmpegBuildRoot.get())
        for ((subdir, slug) in packs.get()) {
            val pack = File(root, "out/$slug/pack")
            check(packLooksPresent(pack)) {
                "no ffmpeg pack for $slug at $pack — build it in ffmpeg-build: ${FfmpegBuild.buildCommand(slug)}"
            }
            copyPack(pack, if (subdir.isEmpty()) out else File(out, subdir))
            logger.info("ffmpeg: $slug <- ${pack.absolutePath}")
        }
    }

    private fun packLooksPresent(dir: File): Boolean =
        File(dir, "libffmpeg.so").isFile || File(dir, "ffmpeg").isFile

    private fun copyPack(src: File, dest: File) {
        dest.mkdirs()
        dest.listFiles()?.forEach { it.deleteRecursively() }
        src.copyRecursively(dest, overwrite = true)
        listOf("libffmpeg.so", "ffmpeg").forEach { name ->
            File(dest, name).takeIf { it.isFile }?.setExecutable(true)
        }
    }
}
