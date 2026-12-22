package ec.kalo.reconocimiento.internal.service;

import ec.kalo.reconocimiento.ReconocimientoDtos.Reconocimiento;

/** Reconoce la comida de una foto, para el controlador. No sabe nada de HTTP. */
public interface ReconocimientoService {

	String NO_SE_PUDO = "No se pudo reconocer la comida ahora. Intenta otra vez.";

	/**
	 * Revisa la foto (400 si no sirve) y la reconoce con los motores de IA: 422 si no hay comida y 503 si ningún
	 * motor respondió a tiempo.
	 */
	Reconocimiento reconocer(byte[] foto);
}
