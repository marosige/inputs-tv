package me.marosi.inputs.data

import java.util.Base64
import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class PhotoSourcesTest {

    @Test
    fun `bing splits the description from the copyright`() {
        val json = """{"images":[{"startdate":"20261201","urlbase":"/th?id=OHR.EmperorAntarctica_EN-US6872270978",
            "copyright":"Emperor penguins, Queen Maud Land, Antarctica (© Stefan Christmann/Nature Picture Library)",
            "title":"Home of the emperors"}]}"""

        val info = BingImage.parse(json)!!

        assertEquals("20261201", info.id)
        assertEquals("Emperor penguins, Queen Maud Land, Antarctica", info.title)
        assertEquals("© Stefan Christmann/Nature Picture Library", info.credit)
        assertEquals("https://www.bing.com/th?id=OHR.EmperorAntarctica_EN-US6872270978_1920x1080.jpg", info.imageUrl)
    }

    private fun wikimedia(width: Int, height: Int) = """{"image":{
        "title":"File:Lago del Rey, Alemania, 2019-05-17, DD 53-57 PAN.jpg",
        "thumbnail":{"source":"https://upload.wikimedia.org/wikipedia/commons/thumb/b/b3/Lago.jpg/960px-Lago.jpg?utm_source=x","width":640,"height":249},
        "image":{"source":"https://upload.wikimedia.org/wikipedia/commons/b/b3/Lago.jpg?utm_source=x","width":$width,"height":$height},
        "artist":{"text":"Diego Delso"},"license":{"type":"CC BY-SA 4.0"},
        "description":{"text":"Königssee, Germany"}}}"""

    @Test
    fun `wikimedia uses a 1920 px copy of landscape pictures`() {
        val info = WikimediaFeatured.parse(wikimedia(5457, 2123))!!

        assertEquals("Königssee, Germany", info.title)
        assertEquals("© Diego Delso · CC BY-SA 4.0", info.credit)
        assertEquals("https://upload.wikimedia.org/wikipedia/commons/thumb/b/b3/Lago.jpg/1920px-Lago.jpg", info.imageUrl)
    }

    @Test
    fun `wikimedia skips portrait pictures and keeps small originals`() {
        assertNull(WikimediaFeatured.parse(wikimedia(2000, 3000)))
        assertEquals("https://upload.wikimedia.org/wikipedia/commons/b/b3/Lago.jpg", WikimediaFeatured.parse(wikimedia(1600, 900))!!.imageUrl)
    }

    @Test
    fun `earth view reads both place formats and the embedded image`() {
        val bytes = byteArrayOf(1, 2, 3)
        val uri = "data:image/jpeg;base64," + Base64.getEncoder().encodeToString(bytes)
        val old = EarthView.parse("""{"id":"2131","geocode":{"locality":"Runnells","country":"United States"},"attribution":"©2019 Maxar","dataUri":"$uri"}""")!!
        val new = EarthView.parse("""{"id":"14793","region":"Mérida","country":"Mexico","attribution":"©2019 CNES / Airbus","dataUri":"$uri"}""")!!

        assertEquals("Runnells, United States", old.title)
        assertEquals("©2019 Maxar", old.credit)
        assertArrayEquals(bytes, old.imageBytes)
        assertEquals("Mérida, Mexico", new.title)
    }
}
