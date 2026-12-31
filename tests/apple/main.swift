// sheet <rows.txt> <folder with the fonts> <sheet.png>
import Foundation

let given = CommandLine.arguments
let rows = try String(contentsOfFile: given[1], encoding: .utf8)
print(Sheet.draw(rows: rows, fonts: URL(fileURLWithPath: given[2]), to: URL(fileURLWithPath: given[3])))
