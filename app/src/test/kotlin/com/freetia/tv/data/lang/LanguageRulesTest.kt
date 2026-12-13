package com.freetia.tv.data.lang

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class LanguageRulesTest {
    @Test
    fun mapsNamesAndCodesToIso639_3_whenNormalizingTags() {
        assertEquals(listOf("tel", "tam", "hin", "eng"), LanguageRules.normalize("Telugu; ta, HIN | en"))
    }

    @Test
    fun dropsUnknownWords_whenNormalizingTags() {
        assertEquals(emptyList<String>(), LanguageRules.normalize("Klingon, ??"))
        assertEquals(emptyList<String>(), LanguageRules.normalize(""))
    }

    @Test
    fun mergesOdiaSpellings_whenNormalizingTags() {
        assertEquals(listOf("ori"), LanguageRules.normalize("Oriya, ory, Odia"))
    }

    @Test
    fun findsLanguageWord_whenNameContainsIt() {
        assertEquals(listOf("tam"), LanguageRules.detect("Sun Tamil HD", ""))
        assertEquals(listOf("ben"), LanguageRules.detect("News 24", "Bangla"))
    }

    @Test
    fun ignoresSubstrings_whenWordIsPartOfAnotherWord() {
        assertEquals(emptyList<String>(), LanguageRules.detect("Hindustan Times TV", "Tamilnadu Sports"))
        assertEquals(emptyList<String>(), LanguageRules.detect("ZeeTelugu", ""))
    }

    @Test
    fun usesGroupTitle_whenNameHasNoLanguage() {
        assertEquals(listOf("tel"), LanguageRules.detect("Star Sports", "Telugu;Sports"))
    }

    @Test
    fun stripsFeedSuffixAndCase_whenBuildingDirectoryKey() {
        assertEquals("zeetelugu.in", LanguageRules.directoryKey("ZeeTelugu.in@SD"))
        assertEquals("", LanguageRules.directoryKey(""))
    }

    @Test
    fun prefersTagsAndDirectoryOverWords_whenResolving() {
        assertEquals("tel;eng", LanguageRules.resolve("Telugu", "Tamil Movies", "", "eng"))
        assertEquals("tam", LanguageRules.resolve("", "Sun Tamil", "", null))
        assertEquals("", LanguageRules.resolve("", "Plain", "", null))
    }

    @Test
    fun acceptsUnlistedThreeLetterCodes_whenCleaningDirectoryCodes() {
        assertEquals("pus", LanguageRules.cleanDirectoryCode(" PUS "))
        assertNull(LanguageRules.cleanDirectoryCode("und"))
        assertNull(LanguageRules.cleanDirectoryCode("english"))
    }
}
