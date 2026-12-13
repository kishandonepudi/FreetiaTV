package com.freetia.tv.data.lang

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class LanguageSqlTest {
    private val order = LanguageOrder.of(listOf("tel"), mapOf("hin" to 3))

    @Test
    fun bindsLanguageCodesAsArguments_whenBuildingOrderBy() {
        val q = LanguageSql.pagedQuery(LanguageSql.Scope(7L), order, hideAdult = false, hideDead = false)
        assertFalse(q.sql.contains("tel"))
        assertEquals(listOf<Any>(7L, ";tel;", ";hin;"), argsOf(q))
    }

    @Test
    fun joinsPlaylistsAndOrdersByPriority_whenMergedView() {
        val q = LanguageSql.pagedQuery(LanguageSql.Scope(null), order, hideAdult = true, hideDead = true)
        assertTrue(q.sql.contains("ORDER BY p.priority ASC"))
        assertTrue(q.sql.contains("c.isAdult = 0") && q.sql.contains("c.isDead = 0"))
    }

    @Test
    fun filtersByLanguageArgument_whenLanguageSelected() {
        val q = LanguageSql.pagedQuery(LanguageSql.Scope(1L, language = "tam"), order, false, false)
        assertEquals(listOf<Any>(1L, ";tam;", ";tel;", ";hin;"), argsOf(q))
    }

    @Test
    fun keepsMinWithTwoArguments_whenNoLanguagesAreRanked() {
        val q = LanguageSql.pagedQuery(LanguageSql.Scope(1L), LanguageOrder.of(emptyList(), emptyMap<String, Int>()), false, false)
        assertTrue(q.sql.contains("MIN(1000000, 1000000)"))
    }

    private fun argsOf(q: androidx.sqlite.db.SupportSQLiteQuery): List<Any?> {
        val recorder = object : androidx.sqlite.db.SupportSQLiteProgram {
            val values = ArrayList<Any?>()
            override fun bindNull(index: Int) { values.add(null) }
            override fun bindLong(index: Int, value: Long) { values.add(value) }
            override fun bindDouble(index: Int, value: Double) { values.add(value) }
            override fun bindString(index: Int, value: String) { values.add(value) }
            override fun bindBlob(index: Int, value: ByteArray) { values.add(value) }
            override fun clearBindings() {}
            override fun close() {}
        }
        q.bindTo(recorder)
        return recorder.values
    }
}
