package me.marosi.inputs.data

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import me.marosi.inputs.R
import me.marosi.inputs.model.PhotoSource
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.JsonObject
import kotlinx.serialization.json.contentOrNull
import kotlinx.serialization.json.intOrNull
import kotlinx.serialization.json.jsonArray
import kotlinx.serialization.json.jsonObject
import kotlinx.serialization.json.jsonPrimitive
import java.io.File
import java.io.IOException
import java.net.HttpURLConnection
import java.net.URL
import java.net.URLEncoder
import java.time.LocalDate
import java.time.ZoneOffset
import java.time.format.DateTimeFormatter
import java.util.Base64
import java.util.Locale
import java.util.concurrent.ConcurrentHashMap

/** The current background photo of one source, ready to draw. */
data class DailyPhoto(val source: PhotoSource, val id: String, val title: String, val credit: String, val image: ImageBitmap)

/** What a source offers right now: either an image to download or (Earth View) the image itself. */
internal data class PhotoInfo(
    val id: String,
    val title: String,
    val credit: String,
    val imageUrl: String? = null,
    val imageBytes: ByteArray? = null,
)

/**
 * Today's entry on NASA's Astronomy Picture of the Day page. Read from the page itself because the
 * api.nasa.gov endpoint has become unreliable since APOD moved to science.nasa.gov.
 */
internal data class ApodPage(val id: String, val title: String, val credit: String, val imageUrl: String) {
    companion object {
        private val titleRegex = Regex("""<h2 class="display-48[^"]*">\s*(.+?)\s*</h2>""", RegexOption.DOT_MATCHES_ALL)
        private val imageRegex = Regex("""(https://assets\.science\.nasa\.gov/dynamicimage/assets/science/cds/apod/[^"?\s]+\.(?:jpe?g|png|webp))""", RegexOption.IGNORE_CASE)
        private val dateRegex = Regex("""Date:\s*([A-Z][a-z]+ \d{1,2}, \d{4})""")
        private val creditRegex = Regex("""Credit( & Copyright)?:\s*(.+?)\s+(?:Authors|A service of|Tomorrow|Explanation)""")

        /** Null when the page has no picture today (a video, say) or its layout has changed. */
        fun parse(html: String): ApodPage? {
            val titleMatch = titleRegex.find(html) ?: return null
            val title = plainText(titleMatch.groupValues[1])
            // The page also links other days' pictures; today's is the last one before the title.
            val imageUrl = imageRegex.findAll(html.substring(0, titleMatch.range.first)).lastOrNull()?.groupValues?.get(1) ?: return null
            val text = plainText(html)
            val date = dateRegex.find(text)?.groupValues?.get(1)
            val credit = creditRegex.find(text)?.let { match ->
                val names = match.groupValues[2].trim()
                if (match.groupValues[1].isNotEmpty()) "© $names" else names
            } ?: "NASA"
            return ApodPage(id = date ?: imageUrl, title = title, credit = credit, imageUrl = "$imageUrl?w=2048&h=2048&fit=clip")
        }

        private fun plainText(html: String): String = html
            .replace(Regex("<[^>]+>"), " ")
            .replace(Regex("&#(\\d+);")) { it.groupValues[1].toInt().toChar().toString() }
            .replace("&amp;", "&").replace("&quot;", "\"").replace("&lt;", "<").replace("&gt;", ">").replace("&nbsp;", " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }
}


internal val photoJson = Json {
    ignoreUnknownKeys = true
    coerceInputValues = true
}

private fun JsonObject.text(key: String): String? = this[key]?.let { runCatching { it.jsonPrimitive.contentOrNull }.getOrNull() }?.trim()?.takeIf { it.isNotEmpty() }
private fun JsonObject.obj(key: String): JsonObject? = this[key]?.let { runCatching { it.jsonObject }.getOrNull() }

/** Bing's image of the day: always a 16:9 landscape, described as "What, where (© Who)". */
internal object BingImage {
    private val copyrightRegex = Regex("""^(.*?)\s*\((©[^)]*)\)\s*$""")

    fun parse(json: String): PhotoInfo? {
        val image = runCatching { photoJson.parseToJsonElement(json).jsonObject["images"]!!.jsonArray.first().jsonObject }.getOrNull() ?: return null
        val urlBase = image.text("urlbase") ?: return null
        val copyright = image.text("copyright").orEmpty()
        val match = copyrightRegex.find(copyright)
        val description = match?.groupValues?.get(1)?.trim()?.takeIf { it.isNotEmpty() }
        return PhotoInfo(
            id = image.text("startdate") ?: urlBase,
            title = description ?: image.text("title") ?: return null,
            credit = match?.groupValues?.get(2)?.trim() ?: copyright,
            imageUrl = "https://www.bing.com${urlBase}_1920x1080.jpg",
        )
    }
}

/**
 * Wikimedia Commons' picture of the day, from Wikipedia's featured feed. Portrait pictures, maps and
 * the like don't fill a TV, so only landscape ones are used.
 */
internal object WikimediaFeatured {
    private val widthRegex = Regex("""/\d+px-""")

    fun parse(json: String): PhotoInfo? {
        val image = runCatching { photoJson.parseToJsonElement(json).jsonObject.obj("image") }.getOrNull() ?: return null
        val original = image.obj("image") ?: return null
        val width = original["width"]?.jsonPrimitive?.intOrNull ?: return null
        val height = original["height"]?.jsonPrimitive?.intOrNull ?: return null
        if (width < height * 1.2) return null
        val originalUrl = original.text("source")?.substringBefore('?') ?: return null
        // Wikimedia serves scaled copies; a 1920 px wide one is plenty and much smaller than the original.
        val thumbnail = image.obj("thumbnail")?.text("source")?.substringBefore('?')
        val imageUrl = if (width > TARGET_WIDTH && thumbnail != null && widthRegex.containsMatchIn(thumbnail)) {
            thumbnail.replace(widthRegex, "/${TARGET_WIDTH}px-")
        } else {
            originalUrl
        }
        val fileTitle = image.text("title") ?: return null
        val title = image.obj("description")?.text("text")
            ?: fileTitle.removePrefix("File:").substringBeforeLast('.').replace('_', ' ')
        val artist = image.obj("artist")?.text("text")?.lineSequence()?.firstOrNull()?.trim()
        val license = image.obj("license")?.text("type")
        return PhotoInfo(
            id = fileTitle,
            title = title,
            credit = listOfNotNull(artist?.let { "© $it" }, license).joinToString(" · "),
            imageUrl = imageUrl,
        )
    }

    private const val TARGET_WIDTH = 1920
}

/**
 * One Google Earth View satellite picture. The image comes inside the JSON as a data URI. Older
 * entries describe the place with a geocode object, newer ones with region and country fields.
 */
internal object EarthView {
    fun parse(json: String): PhotoInfo? {
        val data = runCatching { photoJson.parseToJsonElement(json).jsonObject }.getOrNull() ?: return null
        val dataUri = data.text("dataUri") ?: return null
        val bytes = runCatching { Base64.getDecoder().decode(dataUri.substringAfter("base64,")) }.getOrNull() ?: return null
        val geocode = data.obj("geocode")
        val place = geocode?.let { it.text("locality") ?: it.text("administrative_area_level_1") } ?: data.text("region")
        val country = geocode?.text("country") ?: data.text("country")
        return PhotoInfo(
            id = data.text("id") ?: return null,
            title = listOfNotNull(place, country).distinct().joinToString(", ").ifEmpty { "Earth" },
            credit = data.text("attribution").orEmpty(),
            imageBytes = bytes,
        )
    }
}

@Serializable
private data class CachedPhoto(val id: String, val title: String, val credit: String, val period: String)

/**
 * Keeps the latest photo of each source on disk, scaled down to TV size. A source is asked at most
 * once a day (Earth View then picks a random picture) and at most once an hour after a failure;
 * without a network the last photo stays.
 */
class DailyPhotoRepository(private val context: Context) {
    private val root = File(context.filesDir, "photos")
    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)

    private val _photos = MutableStateFlow<Map<PhotoSource, DailyPhoto>>(emptyMap())
    val photos: StateFlow<Map<PhotoSource, DailyPhoto>> = _photos.asStateFlow()

    private val jobs = mutableMapOf<PhotoSource, Job>()

    // Written by the refresh jobs of several sources at once.
    private val lastAttempt = ConcurrentHashMap<PhotoSource, Long>()
    private val earthViewIds: List<String> by lazy {
        context.resources.openRawResource(R.raw.earth_view_ids).bufferedReader().use { it.readText() }.split(' ').filter(String::isNotBlank)
    }

    /**
     * For the previews in the background picker: shows what's on disk for every source, and fetches
     * a photo once for the sources that have never had one.
     */
    fun loadPreviews() {
        scope.launch {
            PhotoSource.entries.forEach { source ->
                if (source in _photos.value) return@forEach
                val cached = readMeta(source)?.let { meta -> loadCached(source, meta) }
                if (cached != null) publish(cached) else refresh(source)
            }
        }
    }

    fun refresh(source: PhotoSource) {
        synchronized(jobs) {
            if (jobs[source]?.isActive == true) return
            jobs[source] = scope.launch { refreshNow(source) }
        }
    }

    private fun refreshNow(source: PhotoSource) {
        val cached = readMeta(source)
        if (source !in _photos.value && cached != null) loadCached(source, cached)?.let(::publish)

        val period = LocalDate.now().toString()
        val upToDate = cached?.period == period && source in _photos.value
        val retriedRecently = System.currentTimeMillis() - (lastAttempt[source] ?: 0L) < RETRY_MILLIS
        if (upToDate || retriedRecently) return
        lastAttempt[source] = System.currentTimeMillis()

        runCatching { fetch(source, cached, period) }
    }

    private fun fetch(source: PhotoSource, cached: CachedPhoto?, period: String) {
        // Nothing new (or no picture today, say a video) keeps the last one.
        val info = latest(source, exclude = cached?.id) ?: return
        val isSamePicture = cached != null && cached.id == info.id && imageFile(source).exists()
        if (isSamePicture) {
            writeMeta(source, cached!!.copy(period = period))
            return
        }
        val bytes = info.imageBytes ?: download(info.imageUrl ?: return, MAX_IMAGE_BYTES)
        val bitmap = decodeScaled(bytes) ?: return
        dir(source).mkdirs()
        imageFile(source).outputStream().use { bitmap.compress(Bitmap.CompressFormat.JPEG, 88, it) }
        val meta = CachedPhoto(info.id, info.title, info.credit, period)
        writeMeta(source, meta)
        publish(DailyPhoto(source, meta.id, meta.title, meta.credit, bitmap.asImageBitmap()))
    }

    private fun latest(source: PhotoSource, exclude: String?): PhotoInfo? = when (source) {
        PhotoSource.NASA -> ApodPage.parse(download(NASA_URL, MAX_PAGE_BYTES).decodeToString())?.let {
            PhotoInfo(it.id, it.title, it.credit, imageUrl = it.imageUrl)
        }
        PhotoSource.BING -> {
            val market = URLEncoder.encode(Locale.getDefault().toLanguageTag(), "UTF-8")
            BingImage.parse(download("$BING_URL&mkt=$market", MAX_PAGE_BYTES).decodeToString())
        }
        // Today's picture may be a portrait or a map; then the most recent landscape one is used.
        PhotoSource.WIKIMEDIA -> (0L until WIKIMEDIA_DAYS_BACK).firstNotNullOfOrNull { daysAgo ->
            val date = LocalDate.now(ZoneOffset.UTC).minusDays(daysAgo).format(DateTimeFormatter.ofPattern("yyyy/MM/dd"))
            runCatching { WikimediaFeatured.parse(download("$WIKIMEDIA_URL/$date", MAX_PAGE_BYTES).decodeToString()) }.getOrNull()
        }
        PhotoSource.EARTH_VIEW -> {
            val id = earthViewIds.filter { it != exclude }.random()
            EarthView.parse(download("$EARTH_VIEW_URL/$id.json", MAX_PAGE_BYTES).decodeToString())
        }
    }

    private fun publish(photo: DailyPhoto) = _photos.update { it + (photo.source to photo) }

    private fun dir(source: PhotoSource) = File(root, source.id)
    private fun imageFile(source: PhotoSource) = File(dir(source), "photo.jpg")
    private fun metaFile(source: PhotoSource) = File(dir(source), "photo.json")

    private fun loadCached(source: PhotoSource, meta: CachedPhoto): DailyPhoto? {
        val bitmap = BitmapFactory.decodeFile(imageFile(source).path) ?: return null
        return DailyPhoto(source, meta.id, meta.title, meta.credit, bitmap.asImageBitmap())
    }

    private fun readMeta(source: PhotoSource): CachedPhoto? = runCatching {
        photoJson.decodeFromString(CachedPhoto.serializer(), metaFile(source).readText())
    }.getOrNull()

    private fun writeMeta(source: PhotoSource, meta: CachedPhoto) {
        dir(source).mkdirs()
        metaFile(source).writeText(photoJson.encodeToString(CachedPhoto.serializer(), meta))
    }

    private fun download(url: String, maxBytes: Int): ByteArray {
        val connection = URL(url).openConnection() as HttpURLConnection
        try {
            connection.connectTimeout = TIMEOUT_MILLIS
            connection.readTimeout = TIMEOUT_MILLIS
            connection.setRequestProperty("User-Agent", USER_AGENT)
            if (connection.responseCode !in 200..299) throw IOException("HTTP ${connection.responseCode}")
            connection.inputStream.use { input ->
                val bytes = input.readNBytesCompat(maxBytes + 1)
                if (bytes.size > maxBytes) throw IOException("Response too large")
                return bytes
            }
        } finally {
            connection.disconnect()
        }
    }

    /** Decodes at no more than about twice the screen size, then scales to cover 1920×1080. */
    private fun decodeScaled(bytes: ByteArray): Bitmap? {
        val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
        BitmapFactory.decodeByteArray(bytes, 0, bytes.size, bounds)
        if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return null
        var sample = 1
        while (bounds.outWidth / (sample * 2) >= TARGET_WIDTH && bounds.outHeight / (sample * 2) >= TARGET_HEIGHT) sample *= 2
        val decoded = BitmapFactory.decodeByteArray(bytes, 0, bytes.size, BitmapFactory.Options().apply { inSampleSize = sample })
            ?: return null
        val scale = maxOf(TARGET_WIDTH.toFloat() / decoded.width, TARGET_HEIGHT.toFloat() / decoded.height)
        if (scale >= 1f) return decoded
        return Bitmap.createScaledBitmap(decoded, (decoded.width * scale).toInt(), (decoded.height * scale).toInt(), true)
    }

    private fun java.io.InputStream.readNBytesCompat(limit: Int): ByteArray {
        val out = java.io.ByteArrayOutputStream()
        val buffer = ByteArray(64 * 1024)
        while (out.size() < limit) {
            val read = read(buffer, 0, minOf(buffer.size, limit - out.size()))
            if (read < 0) break
            out.write(buffer, 0, read)
        }
        return out.toByteArray()
    }

    private companion object {
        /** One request a day; science.nasa.gov's robots.txt allows it. */
        const val NASA_URL = "https://science.nasa.gov/apod/"
        const val BING_URL = "https://www.bing.com/HPImageArchive.aspx?format=js&idx=0&n=1"
        const val WIKIMEDIA_URL = "https://en.wikipedia.org/api/rest_v1/feed/featured"
        const val WIKIMEDIA_DAYS_BACK = 7L
        const val EARTH_VIEW_URL = "https://www.gstatic.com/prettyearth/assets/data/v3"
        const val TARGET_WIDTH = 1920
        const val TARGET_HEIGHT = 1080
        const val TIMEOUT_MILLIS = 15_000
        const val MAX_PAGE_BYTES = 4 * 1024 * 1024
        const val MAX_IMAGE_BYTES = 40 * 1024 * 1024
        const val RETRY_MILLIS = 60 * 60 * 1000L

        /** Wikimedia asks API clients to say who they are and where to find out more. */
        const val USER_AGENT = "Inputs-TV (https://github.com/marosige/inputs-tv)"
    }
}
