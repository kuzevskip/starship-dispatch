import PDFKit
import AppKit
let pdfURL = URL(fileURLWithPath: CommandLine.arguments[1])
let outDir = URL(fileURLWithPath: CommandLine.arguments[2])
guard let doc = PDFDocument(url: pdfURL) else { print("cannot open"); exit(1) }
print("pages: \(doc.pageCount)")
for i in 0..<doc.pageCount {
    guard let page = doc.page(at: i) else { continue }
    let box = page.bounds(for: .mediaBox)
    let img = page.thumbnail(of: NSSize(width: box.width * 1.1, height: box.height * 1.1), for: .mediaBox)
    guard let tiff = img.tiffRepresentation, let rep = NSBitmapImageRep(data: tiff),
          let png = rep.representation(using: .png, properties: [:]) else { continue }
    try png.write(to: outDir.appendingPathComponent(String(format: "p%02d.png", i + 1)))
}
