// Uso: reconocedor-apple <ruta-de-la-foto.jpg>
// Escribe por stdout el JSON del plato: {"plato", "alimentos": [{"nombre", "gramos", "kcal", "proteinas",
// "carbohidratos", "grasas"}], "puntajeSalud"}. Los errores van por stderr y terminan con un código distinto de 0.
// No da el centro de cada alimento: eso solo lo hace Gemini.
import Foundation
import FoundationModels

/// La misma instrucción que usa Gemini en el backend (GeminiReconocedor.INSTRUCCION), sin la parte del centro.
let instruccion = """
    Eres un nutricionista. Identifica cada alimento distinto del plato principal (proteína, guarnición, fruta, \
    salsa) con gramos estimados, kcal y macros (proteínas, carbohidratos y grasas en gramos) de la cantidad que se \
    ve. Para estimar las porciones, ten en cuenta que el plato suele medir unos 26 cm. Da también un nombre corto \
    del plato y un puntaje de salud del 1 (poco saludable) al 10 (muy saludable). Responde en español.
    """

@Generable
struct Alimento: Encodable {
    @Guide(description: "Nombre corto del alimento, en español")
    var nombre: String
    @Guide(description: "Gramos estimados de este alimento en el plato")
    var gramos: Double
    @Guide(description: "Kilocalorías de esa cantidad")
    var kcal: Double
    @Guide(description: "Gramos de proteínas de esa cantidad")
    var proteinas: Double
    @Guide(description: "Gramos de carbohidratos de esa cantidad")
    var carbohidratos: Double
    @Guide(description: "Gramos de grasas de esa cantidad")
    var grasas: Double
}

@Generable
struct Plato: Encodable {
    @Guide(description: "Nombre corto del plato, en español")
    var plato: String
    @Guide(description: "Cada alimento distinto del plato", .maximumCount(15))
    var alimentos: [Alimento]
    @Guide(description: "Qué tan saludable es, del 1 al 10", .range(1...10))
    var puntajeSalud: Int
}

/// Termina con un mensaje en stderr; el backend no lo muestra, solo mira el código de salida.
func terminar(_ mensaje: String, codigo: Int32) -> Never {
    FileHandle.standardError.write(Data((mensaje + "\n").utf8))
    exit(codigo)
}

let argumentos = CommandLine.arguments
guard argumentos.count == 2 else {
    terminar("Uso: reconocedor-apple <ruta-de-la-foto.jpg>", codigo: 64)
}
guard case .available = SystemLanguageModel.default.availability else {
    terminar("El modelo de Apple no está disponible en esta Mac.", codigo: 69)
}

let foto = URL(fileURLWithPath: argumentos[1])
do {
    let sesion = LanguageModelSession(instructions: instruccion)
    let respuesta = try await sesion.respond(
        to: Prompt {
            "Analiza la comida de esta foto."
            Attachment(imageURL: foto)
        },
        generating: Plato.self
    )
    FileHandle.standardOutput.write(try JSONEncoder().encode(respuesta.content))
} catch {
    terminar("No se pudo reconocer la foto: \(error)", codigo: 1)
}
