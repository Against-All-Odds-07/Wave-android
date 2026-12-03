import org.gradle.api.GradleException
import org.gradle.api.Project
import java.io.File
import java.util.Properties

/** Resolves Android SDK, NDK, and CMake/Ninja tools consistently across native modules. */
object AndroidNdk {
    private const val PREFERRED_NDK_VERSION = "28.2.13676358"
    private val isWindows = System.getProperty("os.name").orEmpty().startsWith("Windows", ignoreCase = true)

    fun findSdk(project: Project): File? {
        val envSdk = sequenceOf("ANDROID_HOME", "ANDROID_SDK_ROOT")
            .mapNotNull { System.getenv(it)?.trim()?.takeIf(String::isNotEmpty) }
            .map(::File)
            .firstOrNull { it.isDirectory }
        if (envSdk != null) return envSdk

        val localProps = project.rootProject.file("local.properties")
        if (localProps.isFile) {
            val props = Properties().apply { localProps.inputStream().use(::load) }
            val dir = props.getProperty("sdk.dir")?.trim()?.takeIf(String::isNotEmpty)?.let(::File)
            if (dir != null && dir.isDirectory) return dir
        }

        val home = System.getProperty("user.home")
        val localAppData = System.getenv("LOCALAPPDATA")
        val defaults = buildList {
            if (!localAppData.isNullOrBlank()) add(File(localAppData, "Android/Sdk"))
            if (!home.isNullOrBlank()) {
                add(File(home, "Library/Android/sdk"))
                add(File(home, "Android/Sdk"))
            }
        }
        return defaults.firstOrNull { it.isDirectory }
    }

    fun findNdk(project: Project): File? {
        val envNdk = System.getenv("ANDROID_NDK_ROOT")?.trim()?.takeIf(String::isNotEmpty)?.let(::File)
        if (envNdk != null && envNdk.isDirectory) return envNdk
        val sdk = findSdk(project) ?: return null
        val ndkRoot = File(sdk, "ndk")
        val preferred = File(ndkRoot, PREFERRED_NDK_VERSION)
        if (preferred.resolve("source.properties").isFile) return preferred
        return ndkRoot.listFiles()?.filter { it.isDirectory }?.maxByOrNull { it.name }
    }

    fun findCmakeAndNinja(project: Project): Pair<String, File?> {
        val exeSuffix = if (isWindows) ".exe" else ""
        val sdk = findSdk(project)
        val sdkCmakeBin = sdk?.resolve("cmake")
            ?.listFiles()
            ?.filter { it.isDirectory }
            ?.sortedByDescending { it.name }
            ?.map { File(it, "bin") }
            ?.firstOrNull { File(it, "cmake$exeSuffix").isFile }
        val cmake = sdkCmakeBin?.let { File(it, "cmake$exeSuffix").absolutePath } ?: "cmake"
        val ninja = sdkCmakeBin?.let { File(it, "ninja$exeSuffix").takeIf(File::isFile) }
        return cmake to ninja
    }

    fun runExec(vararg args: String) {
        val process = ProcessBuilder(*args).redirectErrorStream(true).start()
        val output = process.inputStream.bufferedReader().readText()
        if (process.waitFor() != 0) {
            throw GradleException("command failed: ${args.joinToString(" ")}\n$output")
        }
    }

    fun buildAbi(
        cmake: String,
        ninja: File?,
        toolchain: File,
        sourceDir: File,
        buildDir: File,
        abi: String,
        minSdk: Int,
        extraArgs: List<String> = emptyList(),
    ) {
        buildDir.mkdirs()
        val configArgs = buildList {
            add(cmake)
            if (ninja != null) {
                add("-G")
                add("Ninja")
                add("-DCMAKE_MAKE_PROGRAM=${ninja.absolutePath}")
            }
            addAll(
                listOf(
                    "-S", sourceDir.absolutePath,
                    "-B", buildDir.absolutePath,
                    "-DCMAKE_TOOLCHAIN_FILE=${toolchain.absolutePath}",
                    "-DANDROID_ABI=$abi",
                    "-DANDROID_PLATFORM=android-$minSdk",
                    "-DCMAKE_BUILD_TYPE=Release",
                ),
            )
            addAll(extraArgs)
        }
        runExec(*configArgs.toTypedArray())
        runExec(cmake, "--build", buildDir.absolutePath, "-j", "4")
    }
}
