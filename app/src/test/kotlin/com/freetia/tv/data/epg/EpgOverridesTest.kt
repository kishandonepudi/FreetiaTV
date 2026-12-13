package com.freetia.tv.data.epg

import com.freetia.tv.data.database.EpgMatchRow
import com.freetia.tv.data.model.EpgOverrideEntity
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import java.io.File
import java.nio.file.Files

class EpgOverridesTest {
    private fun row(id: Long, tvg: String = "", name: String = "Chan $id") =
        EpgMatchRow(id = id, tvgId = tvg, epgChannelId = "", tvgName = "", name = name)

    private fun override(key: String, xmltv: String) = EpgOverrideEntity(playlistId = 1, channelKey = key, epgChannelId = xmltv)

    @Test
    fun usesTvgId_whenChannelHasOne() {
        assertEquals("bbc1.uk", EpgOverrideRules.channelKey(" bbc1.uk ", "BBC One"))
    }

    @Test
    fun usesChannelName_whenTvgIdIsBlank() {
        assertEquals("BBC One", EpgOverrideRules.channelKey("  ", " BBC One "))
    }

    @Test
    fun matchesByTvgId_whenNoOverride() {
        val index = EpgMatchIndex(listOf(row(1, "a.uk")), emptyList())
        assertEquals(listOf(1L), index.match("A.UK", "x")?.map { it.id })
    }

    @Test
    fun matchesByName_whenChannelHasNoTvgId() {
        val index = EpgMatchIndex(listOf(row(1, name = "Sky News")), emptyList())
        assertEquals(listOf(1L), index.match("other", "sky-news")?.map { it.id })
    }

    @Test
    fun overrideWins_whenAutomaticMatchPointsElsewhere() {
        val index = EpgMatchIndex(listOf(row(1, "a.uk")), listOf(override("a.uk", "b.uk")))
        assertNull(index.match("a.uk", "A"))
        assertEquals(listOf(1L), index.match("b.uk", "B")?.map { it.id })
    }

    @Test
    fun overrideApplies_whenChannelHasNoTvgIdAndIsKeyedByName() {
        val index = EpgMatchIndex(listOf(row(7, name = "Movies")), listOf(override("Movies", "film.1")))
        assertEquals(listOf(7L), index.match("film.1", "Film")?.map { it.id })
    }

    @Test
    fun otherChannelsKeepAutomaticMatch_whenOneIsOverridden() {
        val index = EpgMatchIndex(listOf(row(1, "a.uk"), row(2, "b.uk")), listOf(override("a.uk", "b.uk")))
        assertEquals(setOf(1L, 2L), index.match("b.uk", "B")?.map { it.id }?.toSet())
    }

    @Test
    fun ignoresOverride_whenItsTargetIsBlank() {
        val index = EpgMatchIndex(listOf(row(1, "a.uk")), listOf(override("a.uk", "")))
        assertEquals(listOf(1L), index.match("a.uk", "A")?.map { it.id })
    }

    @Test
    fun filtersByNameOrId_whenQueryTyped() {
        val text = "bbc1.uk\tBBC One\nitv.uk\tITV\nnews.1\tSky News\n"
        val hits = XmltvChannelList.filter(text.reader().buffered(), "NEWS", 10)
        assertEquals(listOf("news.1"), hits.map { it.id })
        assertEquals(listOf("bbc1.uk"), XmltvChannelList.filter(text.reader().buffered(), "bbc1", 10).map { it.id })
    }

    @Test
    fun stopsAtLimit_whenManyChannelsMatch() {
        val text = (1..50).joinToString("\n") { "id$it\tName $it" }
        assertEquals(5, XmltvChannelList.filter(text.reader().buffered(), "", 5).size)
    }

    @Test
    fun listIsReplaced_onlyWhenCommitted() {
        val dir = Files.createTempDirectory("epgl").toFile()
        try {
            val list = XmltvChannelList(dir, 3)
            list.openWriter().use { it.add("a", "Alpha\tTabbed") }
            assertEquals(false, list.hasList())
            list.commit()
            assertEquals(listOf(XmltvChannelInfo("a", "Alpha Tabbed")), list.search(""))
            list.openWriter().use { it.add("b", "Beta") }
            list.discard()
            assertEquals(listOf("a"), list.search("").map { it.id })
        } finally {
            File(dir.path).deleteRecursively()
        }
    }
}
