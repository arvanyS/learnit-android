package com.mctech.learnit.words.domain

import org.junit.Assert.assertEquals
import org.junit.Test

class WordParserTest {
    private fun one(line: String): ParsedWord = WordParser.parse(line).words.single()

    @Test fun twoWayByDefault() {
        assertEquals(ParsedWord("book", "kitap, defter", oneWay = false), one("book, kitap, defter"))
        assertEquals(ParsedWord("apple", "elma", oneWay = false), one("apple, elma"))
    }

    @Test fun trailingOneLocks() {
        assertEquals(ParsedWord("book", "kitap, defter", oneWay = true), one("book, kitap, defter, 1"))
        assertEquals(ParsedWord("run", "koşmak", oneWay = true), one("run, koşmak , 1 "))
    }

    @Test fun loneOneIsAMeaning() {
        assertEquals(ParsedWord("one", "1", oneWay = false), one("one, 1"))
    }

    @Test fun countsLocked() {
        assertEquals(1, WordParser.parse("a, b, 1\nc, d").locked)
    }
}
