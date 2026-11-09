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
}
