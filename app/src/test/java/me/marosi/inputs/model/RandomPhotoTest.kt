package me.marosi.inputs.model

import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RandomPhotoTest {

    @Test
    fun `each opening shows a different source than the last`() {
        val random = Random(1)
        var previous: PhotoSource? = null
        repeat(200) {
            val next = nextRandomPhotoSource(previous, available = emptySet(), random = random)
            assertNotEquals(previous, next)
            previous = next
        }
    }

    @Test
    fun `every source comes up`() {
        val random = Random(2)
        val seen = (1..200).map { nextRandomPhotoSource(PhotoSource.NASA, available = emptySet(), random = random) }.toSet()
        assertEquals(PhotoSource.entries.toSet() - PhotoSource.NASA, seen)
    }

    @Test
    fun `only sources with a photo are picked once some have one`() {
        val random = Random(3)
        repeat(50) {
            assertEquals(PhotoSource.BING, nextRandomPhotoSource(PhotoSource.NASA, available = setOf(PhotoSource.BING), random = random))
        }
        // With only the current one available it stays rather than showing nothing.
        assertEquals(PhotoSource.BING, nextRandomPhotoSource(PhotoSource.BING, available = setOf(PhotoSource.BING), random = random))
    }

    @Test
    fun `fixed backgrounds ignore the random pick`() {
        assertEquals(PhotoSource.NASA, HomeBackground.NASA_DAILY.photoSource(PhotoSource.BING))
        assertEquals(PhotoSource.BING, HomeBackground.RANDOM_PHOTO.photoSource(PhotoSource.BING))
        assertNull(HomeBackground.INPUT_COLOR.photoSource(PhotoSource.BING))
    }
}
