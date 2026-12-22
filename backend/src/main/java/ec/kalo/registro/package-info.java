/**
 * Registro de las comidas del día. Otros módulos solo pueden usar {@link ec.kalo.registro.RegistroApi} y
 * {@link ec.kalo.registro.ComidaSincronizada}; todo lo de {@code internal} es privado del módulo. Usa la API de
 * {@code alimentos} para comprobar que exista el producto de una comida.
 */
@ApplicationModule(displayName = "Registro de comidas", allowedDependencies = { "compartido", "alimentos" })
package ec.kalo.registro;

import org.springframework.modulith.ApplicationModule;
