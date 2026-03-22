import AppKit
import Foundation

struct SpriteInfo {
    let path: String
    let image: NSImage
    let cgImage: CGImage
    let alphaBounds: CGRect
}

let fileManager = FileManager.default
let root = URL(fileURLWithPath: fileManager.currentDirectoryPath)
let spritePaths = [
    "assets/sprites/enemy_right1.png",
    "assets/sprites/enemy_right2.png",
    "assets/sprites/enemy_left1.png",
    "assets/sprites/enemy_left2.png",
    "assets/sprites/enemy_up.png",
    "assets/sprites/enemy_down.png",
]

let canvasWidth = 1365
let canvasHeight = 2048

func loadInfo(path: String) throws -> SpriteInfo {
    let url = root.appendingPathComponent(path)
    guard let image = NSImage(contentsOf: url) else {
        throw NSError(domain: "normalize_enemy_sprites", code: 1, userInfo: [NSLocalizedDescriptionKey: "Failed to load \(path)"])
    }

    var proposedRect = CGRect(origin: .zero, size: image.size)
    guard let cgImage = image.cgImage(forProposedRect: &proposedRect, context: nil, hints: nil) else {
        throw NSError(domain: "normalize_enemy_sprites", code: 2, userInfo: [NSLocalizedDescriptionKey: "Failed to create CGImage for \(path)"])
    }

    guard let dataProvider = cgImage.dataProvider, let data = dataProvider.data else {
        throw NSError(domain: "normalize_enemy_sprites", code: 3, userInfo: [NSLocalizedDescriptionKey: "Missing data for \(path)"])
    }

    let bytes = CFDataGetBytePtr(data)!
    let bytesPerRow = cgImage.bytesPerRow
    let width = cgImage.width
    let height = cgImage.height

    var minX = width
    var minY = height
    var maxX = -1
    var maxY = -1

    for y in 0..<height {
        for x in 0..<width {
            let pixelIndex = y * bytesPerRow + x * 4
            let alpha = bytes[pixelIndex + 3]
            if alpha > 0 {
                minX = min(minX, x)
                minY = min(minY, y)
                maxX = max(maxX, x)
                maxY = max(maxY, y)
            }
        }
    }

    guard maxX >= minX, maxY >= minY else {
        throw NSError(domain: "normalize_enemy_sprites", code: 4, userInfo: [NSLocalizedDescriptionKey: "No visible pixels in \(path)"])
    }

    let alphaBounds = CGRect(
        x: minX,
        y: minY,
        width: maxX - minX + 1,
        height: maxY - minY + 1
    )

    return SpriteInfo(path: path, image: image, cgImage: cgImage, alphaBounds: alphaBounds)
}

func writeNormalized(info: SpriteInfo, targetVisibleHeight: CGFloat) throws {
    guard let cropped = info.cgImage.cropping(to: info.alphaBounds) else {
        throw NSError(domain: "normalize_enemy_sprites", code: 5, userInfo: [NSLocalizedDescriptionKey: "Failed to crop \(info.path)"])
    }

    let scale = targetVisibleHeight / info.alphaBounds.height
    let drawWidth = info.alphaBounds.width * scale
    let drawHeight = info.alphaBounds.height * scale
    let drawX = (CGFloat(canvasWidth) - drawWidth) / 2
    let drawY = 0.0

    guard let context = CGContext(
        data: nil,
        width: canvasWidth,
        height: canvasHeight,
        bitsPerComponent: 8,
        bytesPerRow: canvasWidth * 4,
        space: CGColorSpaceCreateDeviceRGB(),
        bitmapInfo: CGImageAlphaInfo.premultipliedLast.rawValue
    ) else {
        throw NSError(domain: "normalize_enemy_sprites", code: 6, userInfo: [NSLocalizedDescriptionKey: "Failed to create context"])
    }

    context.clear(CGRect(x: 0, y: 0, width: canvasWidth, height: canvasHeight))
    context.interpolationQuality = .high
    context.draw(cropped, in: CGRect(x: drawX, y: drawY, width: drawWidth, height: drawHeight))

    guard let normalized = context.makeImage() else {
        throw NSError(domain: "normalize_enemy_sprites", code: 7, userInfo: [NSLocalizedDescriptionKey: "Failed to render \(info.path)"])
    }

    let rep = NSBitmapImageRep(cgImage: normalized)
    guard let pngData = rep.representation(using: .png, properties: [:]) else {
        throw NSError(domain: "normalize_enemy_sprites", code: 8, userInfo: [NSLocalizedDescriptionKey: "Failed to encode \(info.path)"])
    }

    let outputURL = root.appendingPathComponent(info.path)
    try pngData.write(to: outputURL)
}

do {
    let infos = try spritePaths.map(loadInfo)
    let targetVisibleHeight = infos.map { $0.alphaBounds.height }.max() ?? CGFloat(canvasHeight)

    for info in infos {
        print("\(info.path): alphaBounds=\(info.alphaBounds)")
    }
    print("targetVisibleHeight=\(targetVisibleHeight)")

    for info in infos {
        try writeNormalized(info: info, targetVisibleHeight: targetVisibleHeight)
    }
} catch {
    fputs("normalize_enemy_sprites failed: \(error.localizedDescription)\n", stderr)
    exit(1)
}
