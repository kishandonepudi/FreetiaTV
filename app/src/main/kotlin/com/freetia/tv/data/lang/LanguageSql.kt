package com.freetia.tv.data.lang

import androidx.sqlite.db.SimpleSQLiteQuery
import androidx.sqlite.db.SupportSQLiteQuery

/**
 * The language-ordered twin of the paged Home queries. Room's @Query is static, but the rank list (the user's
 * languages, then the biggest others) is not, so the ORDER BY is built here from validated 3-letter codes and bound
 * as arguments; nothing from a playlist is ever concatenated into the SQL text.
 */
object LanguageSql {
    private const val UNKNOWN = 1_000_000

    /** Which rows to list. [playlistId] null = every playlist (the merged view, playlist priority first). */
    data class Scope(
        val playlistId: Long?,
        val category: String? = null,
        val region: String? = null,
        val language: String? = null,
    )

    fun pagedQuery(scope: Scope, order: LanguageOrder, hideAdult: Boolean, hideDead: Boolean): SupportSQLiteQuery {
        val args = ArrayList<Any>()
        val where = StringBuilder("1 = 1")
        if (scope.playlistId != null) { where.append(" AND c.playlistId = ?"); args += scope.playlistId }
        if (scope.category != null) {
            where.append(" AND (';' || REPLACE(c.groupTitle, '; ', ';') || ';') LIKE ?")
            args += "%;${scope.category};%"
        }
        if (scope.region != null) { where.append(" AND (';' || c.tvgCountry || ';') LIKE ?"); args += "%;${scope.region};%" }
        if (scope.language != null) { where.append(" AND instr(';' || c.autoLanguage || ';', ?) > 0"); args += ";${scope.language};" }
        if (hideAdult) where.append(" AND c.isAdult = 0 AND c.isMarkedAdult = 0")
        if (hideDead) where.append(" AND c.isDead = 0")

        val codes = order.ranked.filter { it.length == 3 && it.all(Char::isLowerCase) }
        val rank = StringBuilder("MIN($UNKNOWN, $UNKNOWN")
        codes.forEachIndexed { i, code ->
            rank.append(", CASE WHEN instr(';' || c.autoLanguage || ';', ?) > 0 THEN $i ELSE $UNKNOWN END")
            args += ";$code;"
        }
        rank.append(")")

        val priority = if (scope.playlistId == null) "p.priority ASC, " else ""
        val join = if (scope.playlistId == null) "JOIN playlists p ON p.id = c.playlistId" else ""
        // Rank args come after the WHERE args in the text, so they are appended after them above too.
        val sql = "SELECT c.* FROM channels c $join WHERE $where ORDER BY $priority$rank ASC, c.number ASC, c.name ASC"
        return SimpleSQLiteQuery(sql, args.toTypedArray())
    }
}
