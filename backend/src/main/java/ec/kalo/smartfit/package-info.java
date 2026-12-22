/**
 * SmartFit, el sistema externo (simulado) que contrató Kalo: envía su base de socios en cargas masivas por SOAP
 * ({@code /ws}, con su propia credencial). El administrador las revisa por REST. Otros módulos solo pueden usar
 * {@link ec.kalo.smartfit.SmartfitApi} y {@link ec.kalo.smartfit.ResumenDeCarga}; todo lo de {@code internal} es
 * privado del módulo.
 */
@ApplicationModule(displayName = "SmartFit", allowedDependencies = "compartido")
package ec.kalo.smartfit;

import org.springframework.modulith.ApplicationModule;
