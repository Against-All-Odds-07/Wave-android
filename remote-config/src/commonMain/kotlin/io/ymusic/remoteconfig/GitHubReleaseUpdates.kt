package io.ymusic.remoteconfig

import kmpcommon.io.buffer
import kmpcommon.log.Logger
import kmphttp.HttpStatusException
import kmphttp.KmpHttpClient
import kmphttp.RequestBuilder
import kmphttp.asyncSource
import kmphttp.json.JsonReader
import kmphttp.utf8String
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.IO
import kotlinx.coroutines.withContext
import kotlinx.serialization.json.JsonObject
import okio.use
import projectcommon.json.boolOrNull
import projectcommon.json.longOrNull
import projectcommon.json.objects
import projectcommon.json.stringOrNull
import kotlin.time.Duration.Companion.seconds

/** Default GitHub repository hosting Wave Android releases. */
const val WAVE_GITHUB_REPO = "Against-All-Odds-07/Wave-android"
const val WAVE_GITHUB_API_BASE = "https://api.github.com"
const val WAVE_GITHUB_RELEASES_PAGE = "https://github.com/$WAVE_GITHUB_REPO/releases"

/** Result of querying GitHub Releases for a newer Wave APK. */
sealed class GitHubReleaseCheck {
    data class Update(val update: AppUpdate) : GitHubReleaseCheck()
    data object UpToDate : GitHubReleaseCheck()
    data class Failed(val error: Throwable) : GitHubReleaseCheck()
}

/** Parsed asset metadata from a GitHub Release JSON payload. */
data class GitHubReleaseAsset(
    val name: String,
    val size: Long,
    val downloadUrl: String,
    val sha256: String? = null,
)

/** Comparable semantic version extracted from tags/titles such as `v0.1.3` or `Wave-v0.1.3`. */
data class WaveSemVer(
    val parts: List<Int>,
    val preRelease: List<String> = emptyList(),
) : Comparable<WaveSemVer> {
    val major: Int get() = parts.getOrElse(0) { 0 }
    val minor: Int get() = parts.getOrElse(1) { 0 }
    val patch: Int get() = parts.getOrElse(2) { 0 }

    override fun compareTo(other: WaveSemVer): Int {
        val count = maxOf(parts.size, other.parts.size)
        for (i in 0 until count) {
            val a = parts.getOrElse(i) { 0 }
            val b = other.parts.getOrElse(i) { 0 }
            if (a != b) return a.compareTo(b)
        }
        val aStable = preRelease.isEmpty()
        val bStable = other.preRelease.isEmpty()
        if (aStable != bStable) return if (aStable) 1 else -1

        val preCount = maxOf(preRelease.size, other.preRelease.size)
        for (i in 0 until preCount) {
            val aId = preRelease.getOrNull(i) ?: return -1
            val bId = other.preRelease.getOrNull(i) ?: return 1
            val aNum = aId.toIntOrNull()
            val bNum = bId.toIntOrNull()
            val cmp = when {
                aNum != null && bNum != null -> aNum.compareTo(bNum)
                aNum != null -> -1
                bNum != null -> 1
                else -> aId.lowercase().compareTo(bId.lowercase())
            }
            if (cmp != 0) return cmp
        }
        return 0
    }

    /** Monotonic positive versionCode approximation used as a fallback cache/offer key. */
    fun encodeSyntheticVersionCode(): Int =
        ((major.toLong() * 1_000_000L) + (minor.toLong() * 1_000L) + patch.toLong())
            .coerceIn(1L, Int.MAX_VALUE.toLong())
            .toInt()
}

private val VERSION_EXTRACT_REGEX = Regex("""(?:^|[^0-9])(\d+(?:\.\d+)+)(?:-([0-9A-Za-z.-]+))?""")
private val SHA256_HEX_REGEX = Regex("""^[0-9a-fA-F]{64}$""")
private val SHA256SUM_LINE_REGEX = Regex("""^\s*([0-9a-fA-F]{64})\s+[* ]?(.+?)\s*$""")
private val NON_PRERELEASE_SUFFIX_TOKENS = setOf(
    "apk", "arm64", "v8a", "armeabi", "v7a", "arm32", "armv7", "x86", "x86_64", "release", "debug", "universal",
)

/**
 * Extracts a comparable version from tag names or titles like `v0.1.3`, `Wave-v0.1.3`,
 * `release-0.1.3`, `prerelease-0.1.3-beta.1`, or `Wave-v0.1.0.apk`.
 */
fun parseWaveSemVer(raw: String, isPrereleaseFlag: Boolean = false): WaveSemVer? {
    val cleaned = raw.trim().removeSuffix(".apk").removeSuffix(".APK")
    if (cleaned.isEmpty()) return null
    val match = VERSION_EXTRACT_REGEX.find(cleaned) ?: return null
    val numericParts = match.groupValues[1].split('.').mapNotNull { it.toIntOrNull() }
    if (numericParts.isEmpty()) return null

    val rawSuffix = match.groupValues[2]
    val preRelease = if (rawSuffix.isNotEmpty()) {
        val tokens = rawSuffix.split('.', '-').filter { it.isNotEmpty() }
        // Asset filenames embed ABI/flavor tokens (`-arm64-v8a-release`) rather than semver prereleases.
        if (tokens.any { it.lowercase() in NON_PRERELEASE_SUFFIX_TOKENS }) emptyList() else tokens
    } else if (isPrereleaseFlag || cleaned.contains("prerelease", ignoreCase = true)) {
        listOf("pre")
    } else {
        emptyList()
    }
    return WaveSemVer(parts = numericParts, preRelease = preRelease)
}

/** Parses GitHub API asset `digest` values (`"sha256:<hex>"`). */
fun parseGitHubDigest(digest: String?): String? {
    val raw = digest?.trim()?.lowercase() ?: return null
    if (!raw.startsWith("sha256:")) return null
    val hex = raw.removePrefix("sha256:")
    return hex.takeIf { SHA256_HEX_REGEX.matches(it) }
}

/** Finds the hex SHA-256 checksum for [assetName] inside a `SHA256SUMS` file produced by `sha256sum`. */
fun parseSha256Sums(content: String, assetName: String): String? {
    val target = assetName.substringAfterLast('/').trim()
    for (line in content.lineSequence()) {
        val match = SHA256SUM_LINE_REGEX.matchEntire(line) ?: continue
        val hash = match.groupValues[1].lowercase()
        val file = match.groupValues[2].trim().removePrefix("./").substringAfterLast('/')
        if (file.equals(target, ignoreCase = true)) return hash
    }
    return null
}

/** Selects the best downloadable APK asset matching the device's [supportedAbis] priority order. */
fun selectReleaseApkAsset(assets: List<GitHubReleaseAsset>, supportedAbis: List<String>): GitHubReleaseAsset? {
    val apks = assets.filter { it.name.endsWith(".apk", ignoreCase = true) && it.downloadUrl.isNotBlank() && it.size > 0L }
    if (apks.isEmpty()) return null

    for (abi in supportedAbis) {
        val aliases = abiAliasesFor(abi)
        val matched = apks.firstOrNull { asset -> aliases.any { token -> containsToken(asset.name, token) } }
        if (matched != null) return matched
    }

    apks.firstOrNull { containsToken(it.name, "universal") }?.let { return it }
    val foreignAbiTokens = listOf("arm64-v8a", "arm64_v8a", "arm64", "aarch64", "armeabi-v7a", "armeabi_v7a", "armeabi", "arm32", "armv7", "x86_64", "x86-64", "x86")
    return apks.firstOrNull { asset -> foreignAbiTokens.none { token -> containsToken(asset.name, token) } }
}

private fun abiAliasesFor(abi: String): List<String> = when (abi.lowercase()) {
    "arm64-v8a" -> listOf("arm64-v8a", "arm64_v8a", "arm64", "aarch64")
    "armeabi-v7a" -> listOf("armeabi-v7a", "armeabi_v7a", "armeabi", "arm32", "armv7")
    "armeabi" -> listOf("armeabi", "armeabi-v7a", "arm32")
    "x86_64" -> listOf("x86_64", "x86-64")
    "x86" -> listOf("x86")
    else -> listOf(abi.lowercase())
}

private fun containsToken(fileName: String, token: String): Boolean =
    Regex("""(?:^|[^a-z0-9])${Regex.escape(token)}(?:[^a-z0-9]|$)""", RegexOption.IGNORE_CASE)
        .containsMatchIn(fileName)

/**
 * Checks [repo] on GitHub Releases for a version strictly newer than [currentVersionName] and
 * resolves an in-app downloadable APK (with SHA-256 verification when `digest` or `SHA256SUMS` is
 * present). Never hides network or HTTP failures behind [GitHubReleaseCheck.UpToDate].
 */
suspend fun fetchLatestGitHubReleaseUpdate(
    client: KmpHttpClient,
    currentVersionName: String,
    currentVersionCode: Int,
    supportedAbis: List<String>,
    repo: String = WAVE_GITHUB_REPO,
    apiBaseUrl: String = WAVE_GITHUB_API_BASE,
    logger: Logger? = null,
): GitHubReleaseCheck {
    val currentSemVer = parseWaveSemVer(currentVersionName)
        ?: return GitHubReleaseCheck.Failed(IllegalArgumentException("Unparseable installed version: $currentVersionName"))
    val base = apiBaseUrl.trimEnd('/')
    val userAgent = "Wave-Android/$currentVersionName"

    return try {
        val release = fetchCandidateRelease(client, base, repo, userAgent)
            ?: return GitHubReleaseCheck.UpToDate

        resolveGitHubReleaseUpdate(
            release = release,
            currentSemVer = currentSemVer,
            currentVersionCode = currentVersionCode,
            supportedAbis = supportedAbis,
            resolveSha256Sums = { assets, apkName ->
                fetchChecksumFromReleaseAssets(client, assets, apkName, userAgent, logger)
            },
        )
    } catch (cancel: CancellationException) {
        throw cancel
    } catch (error: Throwable) {
        logger?.log(Logger.Level.WARN, "GitHub release check failed for $repo", error)
        GitHubReleaseCheck.Failed(error)
    }
}

internal suspend fun resolveGitHubReleaseUpdate(
    release: JsonObject,
    currentSemVer: WaveSemVer,
    currentVersionCode: Int,
    supportedAbis: List<String>,
    resolveSha256Sums: suspend (assets: List<GitHubReleaseAsset>, apkName: String) -> String? = { _, _ -> null },
): GitHubReleaseCheck {
    val tagName = release.stringOrNull("tag_name").orEmpty()
    val releaseTitle = release.stringOrNull("name").orEmpty()
    val prerelease = release.boolOrNull("prerelease") == true
    val htmlUrl = release.stringOrNull("html_url").orEmpty().ifBlank { "$WAVE_GITHUB_RELEASES_PAGE/tag/$tagName" }
    val notes = release.stringOrNull("body").orEmpty().trim()
    val assets = release.objects("assets").mapNotNull { asset ->
        val name = asset.stringOrNull("name") ?: return@mapNotNull null
        val url = asset.stringOrNull("browser_download_url") ?: return@mapNotNull null
        val size = asset.longOrNull("size") ?: 0L
        GitHubReleaseAsset(
            name = name,
            size = size,
            downloadUrl = url,
            sha256 = parseGitHubDigest(asset.stringOrNull("digest")),
        )
    }

    val parsedCandidate = parseWaveSemVer(tagName, prerelease)
        ?: parseWaveSemVer(releaseTitle, prerelease)
        ?: assets.firstNotNullOfOrNull { parseWaveSemVer(it.name, prerelease) }
        ?: return GitHubReleaseCheck.UpToDate

    if (parsedCandidate <= currentSemVer) return GitHubReleaseCheck.UpToDate

    val apkAsset = selectReleaseApkAsset(assets, supportedAbis)
    val sha256 = if (apkAsset != null) {
        apkAsset.sha256 ?: resolveSha256Sums(assets, apkAsset.name)
    } else {
        null
    }.orEmpty()

    val displayVersion = parsedCandidate.parts.joinToString(".") +
        if (parsedCandidate.preRelease.isNotEmpty()) "-${parsedCandidate.preRelease.joinToString(".")}" else ""
    val syntheticVersionCode = maxOf(currentVersionCode + 1, parsedCandidate.encodeSyntheticVersionCode())

    val update = AppUpdate(
        versionCode = syntheticVersionCode,
        versionName = displayVersion,
        notes = notes,
        url = apkAsset?.downloadUrl ?: htmlUrl,
        size = apkAsset?.size ?: 0L,
        sha256 = sha256,
        signature = "",
        changelogUrl = htmlUrl,
        downloadPage = htmlUrl,
        installInApp = apkAsset != null,
    )
    return GitHubReleaseCheck.Update(update)
}

private suspend fun fetchCandidateRelease(
    client: KmpHttpClient,
    apiBaseUrl: String,
    repo: String,
    userAgent: String,
): JsonObject? {
    val latestReq = githubGet("$apiBaseUrl/repos/$repo/releases/latest", userAgent)
    val latestResp = client.execute(latestReq, timeout = 20.seconds)
    latestResp.use { response ->
        if (response.isSuccessful) {
            return withContext(Dispatchers.IO) {
                JsonReader(response.body.asyncSource().buffer()).readObject()
            }
        }
        // 404 from /releases/latest means no non-prerelease published release exists yet (e.g. only prereleases or empty repo).
        if (response.code != 404) {
            throw HttpStatusException(response.code, "GitHub releases/latest HTTP ${response.code}")
        }
    }

    val listReq = githubGet("$apiBaseUrl/repos/$repo/releases?per_page=10", userAgent)
    val listResp = client.execute(listReq, timeout = 20.seconds)
    return listResp.use { response ->
        if (!response.isSuccessful) {
            if (response.code == 404) return@use null
            throw HttpStatusException(response.code, "GitHub releases list HTTP ${response.code}")
        }
        val array = withContext(Dispatchers.IO) {
            JsonReader(response.body.asyncSource().buffer()).readArray()
        }
        array.filterIsInstance<JsonObject>()
            .firstOrNull { obj -> obj.boolOrNull("draft") != true }
    }
}

private suspend fun fetchChecksumFromReleaseAssets(
    client: KmpHttpClient,
    assets: List<GitHubReleaseAsset>,
    apkName: String,
    userAgent: String,
    logger: Logger?,
): String? {
    val sumsAsset = assets.firstOrNull {
        it.name.equals("SHA256SUMS", ignoreCase = true) || it.name.equals("sha256sums.txt", ignoreCase = true)
    } ?: return null
    if (sumsAsset.size <= 0L || sumsAsset.size > MAX_CHECKSUM_ASSET_BYTES) return null

    return try {
        val req = RequestBuilder().url(sumsAsset.downloadUrl)
            .header("User-Agent", userAgent)
            .header("Cache-Control", "no-cache")
            .get().build()
        client.execute(req, timeout = 15.seconds).use { response ->
            if (!response.isSuccessful) return null
            val text = withContext(Dispatchers.IO) { response.body.utf8String() }
            parseSha256Sums(text, apkName)
        }
    } catch (cancel: CancellationException) {
        throw cancel
    } catch (error: Throwable) {
        logger?.log(Logger.Level.WARN, "failed reading SHA256SUMS asset", error)
        null
    }
}

private fun githubGet(url: String, userAgent: String) = RequestBuilder()
    .url(url)
    .header("Accept", "application/vnd.github+json")
    .header("X-GitHub-Api-Version", "2022-11-28")
    .header("User-Agent", userAgent)
    .header("Cache-Control", "no-cache")
    .get()
    .build()

private const val MAX_CHECKSUM_ASSET_BYTES = 256 * 1024L
