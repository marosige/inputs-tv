package me.marosi.inputs.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class ApodPageTest {

    private val image = "https://assets.science.nasa.gov/dynamicimage/assets/science/cds/apod/apod/2026/november/Moon_3200.jpg"

    private fun page(credit: String, title: String = "Supermoon Before Star Cluster") = """
        <meta property="og:image" content="https://assets.science.nasa.gov/content/dam/x.jpeg" />
        <a href="/apod/june"><img src="https://assets.science.nasa.gov/dynamicimage/assets/science/cds/apod/apod/2026/june/eagle.jpg?w=300" /></a>
        <figure><img width="1638" height="2048" src="$image?w=2048&amp;h=2048&amp;fit=clip" srcset="$image?w=150&amp;h=150&amp;fit=clip 120w" /></figure>
        <h2 class="display-48 margin-top-0 margin-bottom-3">$title</h2>
        <p class="media-detail-hero__description"><strong>Explanation:</strong> Sometimes, the Moon visits the Pleiades.</p>
        <p>Tomorrow's picture: open space</p>
        <p>Date: November 30, 2026</p>
        <p>$credit</p>
        <p>Authors &amp; editors: Robert Nemiroff, Jerry Bonnell</p>
    """.trimIndent()

    @Test
    fun `reads the title, date, image and copyright`() {
        val parsed = ApodPage.parse(page("<b>Credit &amp; Copyright:</b> <a href=\"x\">Zubuyer Kaolin</a>"))!!
        assertEquals("Supermoon Before Star Cluster", parsed.title)
        assertEquals("November 30, 2026", parsed.id)
        assertEquals("© Zubuyer Kaolin", parsed.credit)
        assertEquals("$image?w=2048&h=2048&fit=clip", parsed.imageUrl)
    }

    @Test
    fun `a credit without copyright is shown as is`() {
        assertEquals("NASA, ESA, Hubble", ApodPage.parse(page("Image Credit: NASA, ESA, Hubble"))!!.credit)
    }

    @Test
    fun `html entities in the title are decoded`() {
        assertEquals("Earth's Moon – Up Close", ApodPage.parse(page("Credit: NASA", title = "Earth&#039;s Moon &#8211; Up Close"))!!.title)
    }

    @Test
    fun `a day without a picture gives nothing`() {
        assertNull(ApodPage.parse("""<h2 class="display-48">A Video Day</h2><iframe src="https://www.youtube.com/embed/x"></iframe>"""))
    }
}
