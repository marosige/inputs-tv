package me.marosi.inputs.model

import kotlinx.serialization.Serializable
import kotlin.random.Random

/**
 * What's behind the inputs on the home screen: graphite tinted with the focused input's colour, a
 * photo of the day (or a random one of them each time Home opens), a drawn scene, or a plain colour
 * of the user's choice ([LauncherSettings.solidColor]).
 */
@Serializable
enum class HomeBackground {
    INPUT_COLOR,
    RANDOM_PHOTO,
    BING_DAILY,
    WIKIMEDIA_DAILY,
    NASA_DAILY,
    EARTH_VIEW_DAILY,
    WAVES,
    AURORA,
    NEBULA,
    SUNSET,
    SOLID_COLOR,
}

/** Where a photo background comes from. Each source shows a new photo once a day. */
enum class PhotoSource(val id: String) {
    BING("bing"),
    WIKIMEDIA("wikimedia"),
    NASA("nasa"),
    EARTH_VIEW("earth_view"),
}

/** The graphite the app has always used; the default plain colour. */
const val DEFAULT_SOLID_COLOR: Long = 0xFF15161B

/** The photo source behind a fixed photo background, or null for the random and plain ones. */
val HomeBackground.photoSource: PhotoSource?
    get() = when (this) {
        HomeBackground.BING_DAILY -> PhotoSource.BING
        HomeBackground.WIKIMEDIA_DAILY -> PhotoSource.WIKIMEDIA
        HomeBackground.NASA_DAILY -> PhotoSource.NASA
        HomeBackground.EARTH_VIEW_DAILY -> PhotoSource.EARTH_VIEW
        else -> null
    }

/** True for the backgrounds that show a photo. */
val HomeBackground.isPhoto: Boolean get() = this == HomeBackground.RANDOM_PHOTO || photoSource != null

/** The source shown now: the fixed one, or for the random background the current [randomPick]. */
fun HomeBackground.photoSource(randomPick: PhotoSource): PhotoSource? =
    if (this == HomeBackground.RANDOM_PHOTO) randomPick else photoSource

/**
 * The next source for the random background, picked each time the home screen opens. It never
 * repeats [previous], so every opening shows a different photo. When some sources already have a
 * photo ([available]), only those are picked, so the background is never left empty.
 */
fun nextRandomPhotoSource(previous: PhotoSource?, available: Set<PhotoSource>, random: Random = Random.Default): PhotoSource {
    val usable = available.ifEmpty { PhotoSource.entries.toSet() }
    val candidates = (usable - setOfNotNull(previous)).ifEmpty { usable }
    return candidates.random(random)
}
