// Draws the test sheet with Core Text, the text engine of the Mac, the iPhone and the iPad.
import CoreGraphics
import CoreText
import Foundation
import ImageIO

enum Sheet {
    static let row = 120, column = 400, left = 40, baseline = 88
    static let size: CGFloat = 64
    static let plain = "MOJiLM", capped = "MOJi\u{034F}LM"

    static func font(_ family: String, _ file: String, _ fonts: URL) -> CTFont {
        if family == "system" { return CTFontCreateUIFontForLanguage(.system, size, nil)! }
        if file.isEmpty { return CTFontCreateWithName(family as CFString, size, nil) }
        let url = fonts.appendingPathComponent(file) as CFURL
        let found = CTFontManagerCreateFontDescriptorsFromURL(url) as! [CTFontDescriptor]
        return CTFontCreateWithFontDescriptor(found[0], size, nil)
    }

    static func line(_ text: String, _ font: CTFont) -> CTLine {
        let black = CGColor(srgbRed: 0, green: 0, blue: 0, alpha: 1)
        let looks = [kCTFontAttributeName: font, kCTForegroundColorAttributeName: black] as CFDictionary
        return CTLineCreateWithAttributedString(CFAttributedStringCreate(nil, text as CFString, looks)!)
    }

    /// Which drawings of the font a text becomes.
    static func glyphs(_ line: CTLine) -> [String] {
        (CTLineGetGlyphRuns(line) as! [CTRun]).flatMap { run -> [String] in
            var found = [CGGlyph](repeating: 0, count: CTRunGetGlyphCount(run))
            CTRunGetGlyphs(run, CFRange(location: 0, length: 0), &found)
            let looks = CTRunGetAttributes(run) as NSDictionary
            let used = looks[kCTFontAttributeName as String] as! CTFont
            return found.map { CTFontCopyNameForGlyph(used, $0) as String? ?? "\($0)" }
        }
    }

    /// `rows` is the text of rows.txt. Answers with one line for each font.
    static func draw(rows text: String, fonts: URL, to out: URL) -> String {
        let rows = text.split(separator: "\n").map {
            $0.split(separator: "\t", omittingEmptySubsequences: false).map(String.init)
        }
        let height = rows.count * row
        let sheet = CGContext(
            data: nil, width: 2 * column, height: height, bitsPerComponent: 8, bytesPerRow: 0,
            space: CGColorSpace(name: CGColorSpace.sRGB)!,
            bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue)!
        sheet.setFillColor(CGColor(srgbRed: 1, green: 1, blue: 1, alpha: 1))
        sheet.fill(CGRect(x: 0, y: 0, width: 2 * column, height: height))
        var said: [String] = []
        for (at, part) in rows.enumerated() {
            let used = font(part[0], part[2], fonts)
            for (side, text) in [plain, capped].enumerated() {
                sheet.textPosition = CGPoint(x: side * column + left, y: height - at * row - baseline)
                CTLineDraw(line(text, used), sheet)
            }
            let name = CTFontCopyPostScriptName(used) as String
            said.append("\(part[0]) \(part[1]): \(name), \(glyphs(line(capped, used)).joined(separator: " "))")
        }
        let file = CGImageDestinationCreateWithURL(out as CFURL, "public.png" as CFString, 1, nil)!
        CGImageDestinationAddImage(file, sheet.makeImage()!, nil)
        CGImageDestinationFinalize(file)
        return said.joined(separator: "\n")
    }
}
