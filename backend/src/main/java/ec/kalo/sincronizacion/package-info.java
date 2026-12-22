/**
 * La sincronización con el iPhone ({@code POST /sincronizacion}). Orquesta los demás módulos llamando solo a su
 * puerta ({@code AlimentosApi}, {@code RegistroApi}, {@code PesoApi}, {@code RutinasApi} y {@code AjustesApi}).
 * Su propia puerta es {@link ec.kalo.sincronizacion.SincronizacionApi}.
 */
@ApplicationModule(displayName = "Sincronización",
		allowedDependencies = { "compartido", "alimentos", "registro", "peso", "rutinas", "ajustes" })
package ec.kalo.sincronizacion;

import org.springframework.modulith.ApplicationModule;
