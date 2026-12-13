package io.ymusic.remoteconfig

import kmpcommon.io.asAsyncSource
import kmpcommon.io.buffer
import kmphttp.json.JsonReader
import kotlinx.coroutines.test.runTest
import okio.Buffer
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertIs
import kotlin.test.assertNotNull
import kotlin.test.assertNull
import kotlin.test.assertTrue

class GitHubReleaseUpdatesTest {

    @Test
    fun parses_common_wave_tag_and_filename_versions() {
        assertEquals(WaveSemVer(listOf(0, 1, 0)), parseWaveSemVer("Wave-v0.1.0.apk"))
        assertEquals(WaveSemVer(listOf(0, 1, 2)), parseWaveSemVer("0.1.2"))
        assertEquals(WaveSemVer(listOf(0, 1, 3)), parseWaveSemVer("v0.1.3"))
        assertEquals(WaveSemVer(listOf(0, 2, 0)), parseWaveSemVer("release-0.2.0"))
        assertEquals(WaveSemVer(listOf(0, 1, 3), listOf("beta", "1")), parseWaveSemVer("prerelease-0.1.3-beta.1", isPrereleaseFlag = true))
        assertEquals(WaveSemVer(listOf(0, 1, 3)), parseWaveSemVer("wave-0.1.3-arm64-v8a-release.apk"))
        assertNull(parseWaveSemVer("nightly-build"))
    }

    @Test
    fun compares_versions_with_semver_ordering() {
        val v010 = parseWaveSemVer("Wave-v0.1.0.apk")!!
        val v012 = parseWaveSemVer("0.1.2")!!
        val v013Pre = parseWaveSemVer("prerelease-0.1.3-beta.1", isPrereleaseFlag = true)!!
        val v013 = parseWaveSemVer("v0.1.3")!!
        val v020 = parseWaveSemVer("0.2.0")!!

        assertTrue(v010 < v012)
        assertTrue(v012 < v013Pre)
        assertTrue(v013Pre < v013)
        assertTrue(v013 < v020)
    }

    @Test
    fun selects_apk_matching_device_abi_priority() {
        val assets = listOf(
            GitHubReleaseAsset("SHA256SUMS", 200L, "https://example.com/SHA256SUMS"),
            GitHubReleaseAsset("wave-0.1.3-armeabi-v7a-release.apk", 10_000_000L, "https://example.com/arm32.apk"),
            GitHubReleaseAsset("wave-0.1.3-arm64-v8a-release.apk", 10_500_000L, "https://example.com/arm64.apk"),
        )
        assertEquals("wave-0.1.3-arm64-v8a-release.apk", selectReleaseApkAsset(assets, listOf("arm64-v8a", "armeabi-v7a"))?.name)
        assertEquals("wave-0.1.3-armeabi-v7a-release.apk", selectReleaseApkAsset(assets, listOf("armeabi-v7a", "armeabi"))?.name)
        assertNull(selectReleaseApkAsset(assets, listOf("x86_64")))
    }

    @Test
    fun parses_github_digest_and_sha256sums() {
        val hash64 = "a".repeat(64)
        assertEquals(hash64, parseGitHubDigest("sha256:${hash64.uppercase()}"))
        assertNull(parseGitHubDigest("md5:$hash64"))

        val sums = """
            $hash64  wave-0.1.3-arm64-v8a-release.apk
            ${"b".repeat(64)} *./wave-0.1.3-armeabi-v7a-release.apk
        """.trimIndent()
        assertEquals(hash64, parseSha256Sums(sums, "wave-0.1.3-arm64-v8a-release.apk"))
        assertEquals("b".repeat(64), parseSha256Sums(sums, "wave-0.1.3-armeabi-v7a-release.apk"))
        assertNull(parseSha256Sums(sums, "missing.apk"))
    }

    @Test
    fun resolves_newer_release_with_abi_apk_and_sha256() = runTest {
        val hashArm64 = "c".repeat(64)
        val jsonText = """
            {
              "tag_name": "v0.1.3",
              "name": "Wave v0.1.3",
              "html_url": "https://github.com/Against-All-Odds-07/Wave-android/releases/tag/v0.1.3",
              "prerelease": false,
              "body": "Off-white eye care and fixes",
              "assets": [
                {
                  "name": "wave-0.1.3-armeabi-v7a-release.apk",
                  "size": 10160000,
                  "browser_download_url": "https://github.com/Against-All-Odds-07/Wave-android/releases/download/v0.1.3/wave-0.1.3-armeabi-v7a-release.apk"
                },
                {
                  "name": "wave-0.1.3-arm64-v8a-release.apk",
                  "size": 10240000,
                  "digest": "sha256:$hashArm64",
                  "browser_download_url": "https://github.com/Against-All-Odds-07/Wave-android/releases/download/v0.1.3/wave-0.1.3-arm64-v8a-release.apk"
                }
              ]
            }
        """.trimIndent()
        val obj = JsonReader(Buffer().writeUtf8(jsonText).asAsyncSource().buffer()).readObject()

        val result = resolveGitHubReleaseUpdate(
            release = obj,
            currentSemVer = parseWaveSemVer("0.1.2")!!,
            currentVersionCode = 37,
            supportedAbis = listOf("arm64-v8a", "armeabi-v7a"),
        )
        val found = assertIs<GitHubReleaseCheck.Update>(result)
        assertEquals("0.1.3", found.update.versionName)
        assertTrue(found.update.versionCode > 37)
        assertEquals(hashArm64, found.update.sha256)
        assertEquals(10240000L, found.update.size)
        assertTrue(found.update.installInApp)
        assertNotNull(found.update.downloadPage)

        val upToDate = resolveGitHubReleaseUpdate(
            release = obj,
            currentSemVer = parseWaveSemVer("0.1.3")!!,
            currentVersionCode = 38,
            supportedAbis = listOf("arm64-v8a"),
        )
        assertEquals(GitHubReleaseCheck.UpToDate, upToDate)
    }
}
