package me.marosi.inputs.data

import android.content.Context
import android.os.Build
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL

/** Version names such as "1.2" or "v1.10.0", compared number by number. */
internal object AppVersion {
    private fun parts(version: String): List<Int> =
        version.trim().removePrefix("v").removePrefix("V")
            .substringBefore('-')
            .split('.')
            .map { part -> part.takeWhile(Char::isDigit).toIntOrNull() ?: 0 }

    fun isNewer(candidate: String, current: String): Boolean {
        val a = parts(candidate)
        val b = parts(current)
        for (i in 0 until maxOf(a.size, b.size)) {
            val difference = a.getOrElse(i) { 0 } - b.getOrElse(i) { 0 }
            if (difference != 0) return difference > 0
        }
        return false
    }

    private val tagRegex = Regex(""""tag_name"\s*:\s*"([^"]+)"""")

    /** The tag of the latest GitHub release, from the API's JSON response. */
    fun latestTag(json: String): String? = tagRegex.find(json)?.groupValues?.get(1)
}

/**
 * Looks up the latest release on GitHub, so Settings can say when a newer version exists. Checks at
 * most every few hours, only when asked, and keeps quiet when offline or when there's no release.
 */
class UpdateChecker(private val context: Context) {
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private val _newerVersion = MutableStateFlow<String?>(null)

    /** The latest version's name when it is newer than this one, otherwise null. */
    val newerVersion: StateFlow<String?> = _newerVersion.asStateFlow()

    val currentVersion: String by lazy {
        runCatching { context.packageManager.getPackageInfo(context.packageName, 0).versionName }.getOrNull().orEmpty()
    }

    /** True when the Play Store installed this app, so its listing is where an update comes from. */
    val isFromPlayStore: Boolean by lazy {
        runCatching {
            val pm = context.packageManager
            val installer = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                pm.getInstallSourceInfo(context.packageName).installingPackageName
            } else {
                @Suppress("DEPRECATION")
                pm.getInstallerPackageName(context.packageName)
            }
            installer == PLAY_STORE
        }.getOrDefault(false)
    }

    @Volatile private var lastCheck = 0L

    fun check() {
        val now = System.currentTimeMillis()
        if (now - lastCheck < CHECK_INTERVAL_MS) return
        lastCheck = now
        scope.launch {
            val tag = try {
                fetchLatestTag() ?: return@launch
            } catch (_: Exception) {
                // Offline or GitHub unreachable: try again next time Settings opens, not hours later.
                lastCheck = 0L
                return@launch
            }
            _newerVersion.value = tag.removePrefix("v").takeIf { AppVersion.isNewer(tag, currentVersion) }
        }
    }

    /** The latest release's tag, or null when there is no release yet. Throws when it can't ask. */
    private fun fetchLatestTag(): String? {
        val connection = URL(LATEST_RELEASE_URL).openConnection() as HttpURLConnection
        return try {
            connection.connectTimeout = 10_000
            connection.readTimeout = 10_000
            connection.setRequestProperty("Accept", "application/vnd.github+json")
            connection.setRequestProperty("User-Agent", "Inputs-TV")
            if (connection.responseCode == HttpURLConnection.HTTP_NOT_FOUND) return null
            if (connection.responseCode != HttpURLConnection.HTTP_OK) throw IOException("HTTP ${connection.responseCode}")
            AppVersion.latestTag(connection.inputStream.bufferedReader().use { it.readText() })
        } finally {
            connection.disconnect()
        }
    }

    private companion object {
        const val LATEST_RELEASE_URL = "https://api.github.com/repos/marosige/inputs-tv/releases/latest"
        const val PLAY_STORE = "com.android.vending"
        const val CHECK_INTERVAL_MS = 6 * 60 * 60 * 1000L
    }
}
