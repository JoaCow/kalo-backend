// swift-tools-version: 6.2
// Reconocedor de comida con el modelo de Apple (Foundation Models), sin dependencias.
// Lo lanza el backend como respaldo de Gemini. Compilar con: swift build -c release
import PackageDescription

let package = Package(
    name: "reconocedor-apple",
    platforms: [.macOS("27.2")],
    targets: [
        .executableTarget(name: "reconocedor-apple")
    ]
)
