/**
 * Rutinas de entrenamiento, el catálogo de ejercicios con sus músculos, las series hechas y el progreso. Otros
 * módulos solo pueden usar {@link ec.kalo.rutinas.RutinasApi} y sus records ({@code RutinaSincronizada},
 * {@code EjercicioSincronizado}, {@code MusculoSincronizado} y {@code SerieSincronizada}); todo lo de
 * {@code internal} es privado del módulo.
 */
@ApplicationModule(displayName = "Rutinas", allowedDependencies = "compartido")
package ec.kalo.rutinas;

import org.springframework.modulith.ApplicationModule;
