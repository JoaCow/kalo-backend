/**
 * Historial del peso corporal. Otros módulos solo pueden usar {@link ec.kalo.peso.PesoApi} y
 * {@link ec.kalo.peso.PesoSincronizado}; todo lo de {@code internal} es privado del módulo.
 */
@ApplicationModule(displayName = "Peso", allowedDependencies = "compartido")
package ec.kalo.peso;

import org.springframework.modulith.ApplicationModule;
