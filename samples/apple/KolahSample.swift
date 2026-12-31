// A small app for iPhone and iPad that brings the Kolah fonts with it, as your own app would.
//
// 1. Add the .ttf files from fonts/ttf to the app.
// 2. Name each of them in Info.plist under "Fonts provided by application" (UIAppFonts).
// 3. Use the font by its PostScript name, which is the name of the file without ".ttf".
import SwiftUI
import UIKit

/// The i wears a cap: a letter followed by U+034F.
let name = "MOJi\u{034F}LM"

let families = [
    "KolahSans", "KolahPhone", "KolahScreen", "KolahOffice", "KolahBook", "KolahElegant",
    "KolahRound", "KolahHand", "KolahScript", "KolahCode", "KolahPersian",
]

@main
struct KolahSample: App {
    var body: some Scene {
        WindowGroup { Sample() }
    }
}

struct Sample: View {
    var body: some View {
        ScrollView {
            VStack(alignment: .leading, spacing: 10) {
                Text(name)
                    .font(.custom("KolahSans-Bold", size: 66))
                    .frame(maxWidth: .infinity)
                Text("Pasted into a field with a Kolah font").font(.headline)
                Field(font: UIFont(name: "KolahSansBlue-Bold", size: 40)!, about: "kolah").frame(height: 72)
                Text("Pasted into a field with the font of iOS").font(.headline)
                Field(font: .systemFont(ofSize: 40, weight: .bold), about: "system").frame(height: 72)
                Text("All fonts").font(.headline)
                ForEach(families, id: \.self) { family in
                    HStack(alignment: .firstTextBaseline, spacing: 18) {
                        Text(name).font(.custom("\(family)-Regular", size: 32))
                        Text(name).font(.custom("\(family)Blue-Regular", size: 32))
                        Text(family).font(.footnote).foregroundStyle(.secondary)
                    }
                }
            }
            .padding()
        }
    }
}

/// A text field that pastes the name from the clipboard of the system, and notes what has arrived.
struct Field: UIViewRepresentable {
    let font: UIFont
    let about: String

    func makeUIView(context: Context) -> UITextView {
        let view = UITextView()
        view.font = font
        view.isScrollEnabled = false
        view.layer.borderWidth = 1
        view.layer.cornerRadius = 8
        // One field after the other, as somebody would do it.
        DispatchQueue.main.asyncAfter(deadline: .now() + (about == "kolah" ? 1 : 4)) {
            UIPasteboard.general.string = name
            view.paste(nil)
            DispatchQueue.main.asyncAfter(deadline: .now() + 2) { note(view) }
        }
        return view
    }

    func updateUIView(_ view: UITextView, context: Context) {}

    private func note(_ view: UITextView) {
        let folder = FileManager.default.urls(for: .documentDirectory, in: .userDomainMask)[0]
        let characters = view.text.unicodeScalars.map { String(format: "U+%04X", $0.value) }.joined(separator: " ")
        // One step of the cursor passes the letter and its cap.
        let steps = view.text.count
        let text = "\(about): \(characters) | \(steps) steps of the cursor | \(view.font!.fontName)\n"
        try? text.write(to: folder.appendingPathComponent("\(about).txt"), atomically: true, encoding: .utf8)
        #if SHEET
        guard about == "kolah", let rows = try? String(contentsOf: Bundle.main.url(forResource: "rows", withExtension: "txt")!, encoding: .utf8) else { return }
        _ = Sheet.draw(rows: rows, fonts: Bundle.main.bundleURL, to: folder.appendingPathComponent("sheet.png"))
        #endif
    }
}
