package io.ymusic.ui

import io.ymusic.remoteconfig.RemoteConfigData

/** App links resolved strictly from [RemoteConfigData] when configured. */
internal class AppLinks(config: RemoteConfigData?) {
    val website: String? = config?.features?.websiteUrl?.takeIf { it.isNotBlank() }
    val telegram: String? = config?.features?.telegramUrl?.takeIf { it.isNotBlank() }
    val feedbackEmail: String? = config?.features?.feedbackEmail?.takeIf { it.isNotBlank() }
    val feedbackIssue: String? = config?.features?.feedbackIssueUrl?.takeIf { it.isNotBlank() }
    val sourceCode: String? = config?.features?.sourceCodeUrl?.takeIf { it.isNotBlank() }
    val terms: String? = config?.features?.termsUrl?.takeIf { it.isNotBlank() }
    val changelog: String? = config?.features?.changelogUrl?.takeIf { it.isNotBlank() }
}
