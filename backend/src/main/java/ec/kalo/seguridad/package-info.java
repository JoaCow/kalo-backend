/**
 * La seguridad de la API: login con JWT (HS256) y roles, sin sesiones. Aquí está la matriz de permisos
 * ({@code MatrizDePermisos}) y la configuración de Spring Security. No ofrece nada a otros módulos, así que no tiene
 * puerta; todo es interno.
 */
@ApplicationModule(displayName = "Seguridad", allowedDependencies = "compartido")
package ec.kalo.seguridad;

import org.springframework.modulith.ApplicationModule;
