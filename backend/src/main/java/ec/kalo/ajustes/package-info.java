/**
 * Los ajustes de cada usuario: meta diaria, objetivos de macros y datos para calcularlos. Otros módulos solo
 * pueden usar {@link ec.kalo.ajustes.AjustesApi} y {@link ec.kalo.ajustes.AjustesSincronizados}; todo lo de
 * {@code internal} es privado del módulo.
 */
@ApplicationModule(displayName = "Ajustes", allowedDependencies = "compartido")
package ec.kalo.ajustes;

import org.springframework.modulith.ApplicationModule;
