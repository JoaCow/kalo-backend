/**
 * Alimentos envasados: el catálogo propio y la búsqueda en Open Food Facts. Otros módulos solo pueden usar
 * {@link ec.kalo.alimentos.AlimentosApi} y {@link ec.kalo.alimentos.ProductoSincronizado}; todo lo de
 * {@code internal} es privado del módulo.
 */
@ApplicationModule(displayName = "Alimentos", allowedDependencies = "compartido")
package ec.kalo.alimentos;

import org.springframework.modulith.ApplicationModule;
