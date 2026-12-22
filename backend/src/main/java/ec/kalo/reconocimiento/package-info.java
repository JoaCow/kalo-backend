/**
 * Reconocimiento de comida en una foto con IA (Gemini y, de respaldo, el modelo de Apple en la Mac). Otros módulos
 * solo pueden usar {@link ec.kalo.reconocimiento.ReconocimientoApi} y {@link ec.kalo.reconocimiento.ReconocimientoDtos};
 * todo lo de {@code internal} es privado del módulo.
 */
@ApplicationModule(displayName = "Reconocimiento de comida", allowedDependencies = "compartido")
package ec.kalo.reconocimiento;

import org.springframework.modulith.ApplicationModule;
