import Testing
import UnicodeSegmentation
import KotlinStdlib

@Suite("Unicode grapheme export behavior")
struct UnicodeSegmentationExportTests {
    private let source = "a\u{0310}e\u{0301}o\u{0308}\u{0332}\r\n"
    private let clusters = ["a\u{0310}", "e\u{0301}", "o\u{0308}\u{0332}", "\r\n"]

    @Test
    func testGraphemesFollowTheReadmeExample() throws {
        let graphemes = newGraphemes(s: source, isExtended: true)
        #expect(graphemes.asString() == source)
        let iterator = graphemes.iterator()
        for cluster in clusters {
            #expect(iterator.hasNext())
            #expect(try #require(iterator.next() as? String) == cluster)
        }
        #expect(!iterator.hasNext())
    }

    @Test
    func testGraphemeIndicesReturnOffsets() throws {
        let iterator = newGraphemeIndices(s: source, isExtended: true).iterator()
        let offsets: [Int32] = [0, 3, 6, 11]
        for (offset, cluster) in zip(offsets, clusters) {
            #expect(iterator.hasNext())
            let item = try #require(iterator.next() as? GraphemeIndex)
            #expect(item.index == offset)
            #expect(item.value == cluster)
        }
        #expect(!iterator.hasNext())
    }
}
