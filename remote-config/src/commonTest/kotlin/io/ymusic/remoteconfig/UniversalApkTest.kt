package io.ymusic.remoteconfig

import kotlin.test.Test
import kotlin.test.assertEquals

class UniversalApkTest {

    @Test
    fun single_release_works_on_both_arm_architectures() {
        val name = "wave-0.1.3-universal-release.apk"
        val apk = GitHubReleaseAsset(name, 15_000_000L, "https://example.com/$name")
        val assets = listOf(GitHubReleaseAsset("SHA256SUMS", 100L, "https://example.com/SHA256SUMS"), apk)

        assertEquals(WaveSemVer(listOf(0, 1, 3)), parseWaveSemVer(name))
        assertEquals(apk, selectReleaseApkAsset(assets, listOf("armeabi-v7a", "armeabi")))
        assertEquals(apk, selectReleaseApkAsset(assets, listOf("arm64-v8a")))
        assertEquals(apk, selectReleaseApkAsset(assets, listOf("arm64-v8a", "armeabi-v7a")))

        val digest = "a".repeat(64)
        assertEquals(digest, parseSha256Sums("$digest  $name", name))
    }
}
