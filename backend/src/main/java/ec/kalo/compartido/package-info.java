/**
 * Lo compartido por todos los módulos: excepciones con su respuesta HTTP, límites de alimentos, reglas de la
 * sincronización, el usuario actual y la base de las entidades con dueño. No depende de ningún otro módulo.
 */
@ApplicationModule(displayName = "Compartido", allowedDependencies = {})
package ec.kalo.compartido;

import org.springframework.modulith.ApplicationModule;
