// port-lint: tests tests/test.rs
// Copyright 2012-2015 The Rust Project Developers. See the COPYRIGHT
// file at the top-level directory of this distribution and at
// http://rust-lang.org/COPYRIGHT.
//
// Licensed under the Apache License, Version 2.0 <LICENSE-APACHE or
// http://www.apache.org/licenses/LICENSE-2.0> or the MIT license
// <LICENSE-MIT or http://opensource.org/licenses/MIT>, at your
// option. This file may not be copied, modified, or distributed
// except according to those terms.

package io.github.kotlinmania.unicodesegmentation

import io.github.kotlinmania.unicodesegmentation.testdata.testDiff
import io.github.kotlinmania.unicodesegmentation.testdata.testSame
import io.github.kotlinmania.unicodesegmentation.testdata.testSentenceData
import io.github.kotlinmania.unicodesegmentation.testdata.testWordData
import kotlin.test.Test
import kotlin.test.assertEquals

class UpstreamTest {
    @Test
    fun testGraphemes() {
        val extraDiff =
            listOf(
                // Official test suite doesn't include two Prepend chars between two other chars.
                Triple(
                    "\u0020\u0600\u0600\u0020",
                    listOf("\u0020", "\u0600\u0600\u0020"),
                    listOf("\u0020", "\u0600", "\u0600", "\u0020"),
                ),
                // Test for Prepend followed by two Any chars
                Triple(
                    "\u0600\u0020\u0020",
                    listOf("\u0600\u0020", "\u0020"),
                    listOf("\u0600", "\u0020", "\u0020"),
                ),
            )

        val extraSame =
            listOf(
                // family emoji (more than two emoji joined by ZWJ)
                Pair(
                    "\uD83D\uDC68\u200D\uD83D\uDC67\u200D\uD83D\uDC66",
                    listOf("\uD83D\uDC68\u200D\uD83D\uDC67\u200D\uD83D\uDC66"),
                ),
                // cartwheel emoji followed by two fitzpatrick skin tone modifiers
                // (test case from issue #19)
                Pair(
                    "\uD83E\uDD38\uD83C\uDFFE\uD83C\uDFFE",
                    listOf("\uD83E\uDD38\uD83C\uDFFE\uD83C\uDFFE"),
                ),
            )

        assertEquals(972, testSame.size)
        assertEquals(121, testDiff.size)
        for ((s, g) in testSame + extraSame) {
            // test forward iterator
            val ourExtended = s.graphemes(true).toList()
            val ourLegacy = s.graphemes(false).toList()
            assertEquals(g, ourExtended, "$s extended")
            assertEquals(g, ourLegacy, "$s legacy")

            // test reverse iterator
            // Graphemes exposes a forward-only Sequence, with no double-ended iterator operation.
        }

        for ((s, gt, gf) in testDiff + extraDiff) {
            // test forward iterator
            assertEquals(gt, s.graphemes(true).toList(), "$s extended")
            assertEquals(gf, s.graphemes(false).toList(), "$s legacy")

            // test reverse iterator
            // Graphemes exposes a forward-only Sequence, with no double-ended iterator operation.
        }

        // test the indices iterators
        val s = "a\u0310e\u0301o\u0308\u0332\r\n"
        val grInds = s.graphemeIndices(true).toList()
        val expectedIndices =
            listOf(
                GraphemeIndex(0, "a\u0310"),
                GraphemeIndex(3, "e\u0301"),
                GraphemeIndex(6, "o\u0308\u0332"),
                GraphemeIndex(11, "\r\n"),
            )
        assertEquals(expectedIndices, grInds)
        // GraphemeIndices has no reverse iterator or shared consuming iterator size hint.
        // The original initial bounds (1, 13), count 4, and exhausted bounds (0, 0) lack that API.

        // make sure the reverse iterator does the right thing with "\n" at beginning of string
        // The reverse-only CRLF assertion requires the same missing double-ended iterator operation.
    }

    @Test
    fun graphemeIndicesAreEmptyForEmptyInput() {
        assertEquals(emptyList(), "".graphemeIndices(true).toList())
        assertEquals(emptyList(), "".graphemeIndices(false).toList())
    }

    @Test
    fun graphemeIndicesUseUtf8BytesForSupplementaryCharacters() {
        val s = "\uD83D\uDE00a\u0301\uD83C\uDDFA\uD83C\uDDF8"
        val expected =
            listOf(
                GraphemeIndex(0, "\uD83D\uDE00"),
                GraphemeIndex(4, "a\u0301"),
                GraphemeIndex(7, "\uD83C\uDDFA\uD83C\uDDF8"),
            )
        assertEquals(expected, s.graphemeIndices(true).toList())
        assertEquals(expected, s.graphemeIndices(false).toList())
    }

    @Test
    fun testWords() {
        var cases = 0
        for ((s, w) in testWordData() + extraWordTests.asSequence()) {
            // collect into vector for better diagnostics in failure case
            // test forward iterator
            assertEquals(w, s.splitWordBounds().toList(), "Forward word boundaries test for testcase ($s, $w) failed.")

            // test reverse iterator
            // UWordBounds exposes a forward-only Sequence, with no double-ended iterator operation.

            // generate offsets from word string lengths
            val indices = mutableListOf(0)
            var total = 0
            for (part in w) {
                total += part.encodeToByteArray().size
                indices.add(total)
            }
            indices.removeAt(indices.lastIndex)

            // test forward indices iterator
            assertEquals(
                indices,
                s.splitWordBoundIndices().map { it.index }.toList(),
                "Forward word indices test for testcase ($s, $w) failed.",
            )

            // test backward indices iterator
            // UWordBoundIndices has no double-ended iterator operation; a reversed list is not a substitute.
            cases++
        }
        assertEquals(1833, cases)
    }

    @Test
    fun testSentences() {
        var cases = 0
        for ((s, w) in testSentenceData()) {
            // collect into vector for better diagnostics in failure case
            assertEquals(
                w,
                s.splitSentenceBounds().toList(),
                "Forward sentence boundaries test for testcase ($s, $w) failed.",
            )
            cases++
        }
        assertEquals(512, cases)
    }

    @Test
    fun wordAndSentenceIndicesAreEmptyForEmptyInput() {
        assertEquals(emptyList(), "".splitWordBoundIndices().toList())
        assertEquals(emptyList(), "".unicodeWordIndices().toList())
        assertEquals(emptyList(), "".splitSentenceBoundIndices().toList())
    }

    @Test
    fun unicodeWordIndicesUseUtf8BytesAfterFilteredSegments() {
        val source = "\u00E9 \u00B2 \uD83D\uDE00a"
        assertEquals(
            listOf(WordIndex(0, "\u00E9"), WordIndex(3, "\u00B2"), WordIndex(10, "a")),
            source.unicodeWordIndices().toList(),
        )
    }

    // Supplemental byte-offset contract regressions; original test_sentences checks boundaries only.
    @Test
    fun sentenceIndicesUseUtf8BytesForSupplementaryCharacters() {
        val source = "\u00E9! \uD83D\uDE00! A."
        assertEquals(
            listOf(SentenceIndex(0, "\u00E9! "), SentenceIndex(4, "\uD83D\uDE00! "), SentenceIndex(10, "A.")),
            source.splitSentenceBoundIndices().toList(),
        )
    }

    @Test
    fun sentenceIndicesMatchSourceCorpusByteLengths() {
        var cases = 0
        for ((source, expectedSegments) in testSentenceData()) {
            var byteOffset = 0
            val expectedIndices =
                expectedSegments.map { segment ->
                    val entry = SentenceIndex(byteOffset, segment)
                    byteOffset += segment.encodeToByteArray().size
                    entry
                }
            assertEquals(expectedIndices, source.splitSentenceBoundIndices().toList(), source)
            cases++
        }
        assertEquals(512, cases)
    }
}

// Unicode's official tests don't really test longer chains of flag emoji
// TODO This could be improved with more tests like flag emoji with interspersed Extend chars and ZWJ
private val extraWordTests: List<Pair<String, List<String>>> =
    listOf(
        Pair("\uD83C\uDDE6\uD83C\uDDEB\uD83C\uDDE6\uD83C\uDDFD\uD83C\uDDE6\uD83C\uDDF1\uD83C\uDDE9\uD83C\uDDFF\uD83C\uDDE6\uD83C\uDDF8\uD83C\uDDE6\uD83C\uDDE9\uD83C\uDDE6\uD83C\uDDF4", listOf("\uD83C\uDDE6\uD83C\uDDEB", "\uD83C\uDDE6\uD83C\uDDFD", "\uD83C\uDDE6\uD83C\uDDF1", "\uD83C\uDDE9\uD83C\uDDFF", "\uD83C\uDDE6\uD83C\uDDF8", "\uD83C\uDDE6\uD83C\uDDE9", "\uD83C\uDDE6\uD83C\uDDF4")),
        Pair("\uD83C\uDDE6\uD83C\uDDEB\uD83C\uDDE6\uD83C\uDDFD\uD83C\uDDE6\uD83C\uDDF1\uD83C\uDDE9\uD83C\uDDFF\uD83C\uDDE6\uD83C\uDDF8\uD83C\uDDE6\uD83C\uDDE9\uD83C\uDDE6", listOf("\uD83C\uDDE6\uD83C\uDDEB", "\uD83C\uDDE6\uD83C\uDDFD", "\uD83C\uDDE6\uD83C\uDDF1", "\uD83C\uDDE9\uD83C\uDDFF", "\uD83C\uDDE6\uD83C\uDDF8", "\uD83C\uDDE6\uD83C\uDDE9", "\uD83C\uDDE6")),
        Pair("\uD83C\uDDE6\u0061\uD83C\uDDEB\uD83C\uDDE6\uD83C\uDDFD\u0061\uD83C\uDDE6\uD83C\uDDF1\uD83C\uDDE9\uD83C\uDDFF\uD83C\uDDE6\uD83C\uDDF8\uD83C\uDDE6\uD83C\uDDE9\uD83C\uDDE6", listOf("\uD83C\uDDE6", "\u0061", "\uD83C\uDDEB\uD83C\uDDE6", "\uD83C\uDDFD", "\u0061", "\uD83C\uDDE6\uD83C\uDDF1", "\uD83C\uDDE9\uD83C\uDDFF", "\uD83C\uDDE6\uD83C\uDDF8", "\uD83C\uDDE6\uD83C\uDDE9", "\uD83C\uDDE6")),
        Pair("\uD83D\uDC68\u200D\uD83D\uDC68\u200D\uD83D\uDC66", listOf("\uD83D\uDC68\u200D\uD83D\uDC68\u200D\uD83D\uDC66")),
        Pair("\uD83D\uDE0C\uD83D\uDC4E\uD83C\uDFFC", listOf("\uD83D\uDE0C", "\uD83D\uDC4E\uD83C\uDFFC")),
        // perhaps wrong, spaces should not be included?
        Pair("\u0068\u0065\u006C\u006C\u006F\u0020\u0077\u006F\u0072\u006C\u0064", listOf("\u0068\u0065\u006C\u006C\u006F", "\u0020", "\u0077\u006F\u0072\u006C\u0064")),
        Pair("\uD83C\uDDE8\uD83C\uDDE6\uD83C\uDDE8\uD83C\uDDED\uD83C\uDDFF\uD83C\uDDF2\uD83C\uDDFF\u0020\u0068\u0069", listOf("\uD83C\uDDE8\uD83C\uDDE6", "\uD83C\uDDE8\uD83C\uDDED", "\uD83C\uDDFF\uD83C\uDDF2", "\uD83C\uDDFF", "\u0020", "\u0068\u0069")),
    )
