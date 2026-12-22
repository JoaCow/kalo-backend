package ec.kalo.reconocimiento;

import ec.kalo.reconocimiento.ReconocimientoDtos.Reconocimiento;

/**
 * La única puerta del módulo de reconocimiento para los demás módulos: entra una foto y sale un
 * {@link Reconocimiento}. Los motores de IA (Gemini y Apple) son internos.
 */
public interface ReconocimientoApi {

	/** Reconoce la comida de una foto JPEG de 2 MB o menos. */
	Reconocimiento reconocer(byte[] foto);
}
