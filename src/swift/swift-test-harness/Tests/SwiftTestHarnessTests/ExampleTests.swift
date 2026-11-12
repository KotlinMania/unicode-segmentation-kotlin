import Testing
import UnicodeSegmentation
import KotlinStdlib

@Suite("Unicode word export behavior")
struct UnicodeWordExportTests {
    @Test
    func testUnicodeWordsFollowTheReadmeExample() throws {
        let iterator = newUnicodeWords(s: "The quick (\"brown\") fox can't jump 32.3 feet, right?").iterator()
        let expected = ["The", "quick", "brown", "fox", "can't", "jump", "32.3", "feet", "right"]
        for word in expected {
            #expect(iterator.hasNext())
            #expect(try #require(iterator.next() as? String) == word)
        }
        #expect(!iterator.hasNext())
    }

    @Test
    func testSplitWordBoundsKeepsSeparators() throws {
        let iterator = newWordBounds(s: "The quick (\"brown\")  fox").iterator()
        let expected = ["The", " ", "quick", " ", "(", "\"", "brown", "\"", ")", "  ", "fox"]
        for word in expected {
            #expect(iterator.hasNext())
            #expect(try #require(iterator.next() as? String) == word)
        }
        #expect(!iterator.hasNext())
    }

    @Test
    func testWordIndicesReturnUtf8ByteOffsets() throws {
        let source = "Brr, it's 29.3\u{00B0}F!"
        let iterator = newWordBoundIndices(s: source).iterator()
        let expected = ["Brr", ",", " ", "it's", " ", "29.3", "\u{00B0}", "F", "!"]
        let offsets: [Int32] = [0, 3, 4, 5, 9, 10, 14, 16, 17]
        for (offset, word) in zip(offsets, expected) {
            #expect(iterator.hasNext())
            let item = try #require(iterator.next() as? WordIndex)
            #expect(item.index == offset)
            #expect(item.value == word)
        }
        #expect(!iterator.hasNext())
    }

    // Supplemental UTF-8 byte-offset contract case with BMP and supplementary scalars.
    @Test
    func testSentenceIndicesReturnUtf8ByteOffsets() throws {
        let source = "\u{00E9}! \u{1F600}! A."
        let iterator = newSentenceBoundIndices(source: source).iterator()
        let expected = ["\u{00E9}! ", "\u{1F600}! ", "A."]
        let offsets: [Int32] = [0, 4, 10]
        for (offset, sentence) in zip(offsets, expected) {
            #expect(iterator.hasNext())
            let item = try #require(iterator.next() as? SentenceIndex)
            #expect(item.index == offset)
            #expect(item.value == sentence)
        }
        #expect(!iterator.hasNext())
    }
}
