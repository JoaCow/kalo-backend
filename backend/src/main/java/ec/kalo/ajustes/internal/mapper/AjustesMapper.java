package ec.kalo.ajustes.internal.mapper;

import ec.kalo.ajustes.AjustesSincronizados;
import ec.kalo.ajustes.internal.entity.Ajustes;

/** Convierte entre la entidad {@link Ajustes} y {@link AjustesSincronizados}. */
public final class AjustesMapper {

	private AjustesMapper() {
	}

	public static Ajustes nuevos(AjustesSincronizados datos) {
		Ajustes ajustes = new Ajustes();
		actualizar(ajustes, datos);
		return ajustes;
	}

	public static void actualizar(Ajustes ajustes, AjustesSincronizados datos) {
		ajustes.cambiarMeta(datos.metaKcalDiaria(), datos.modificadoEn());
		ajustes.cambiarObjetivos(datos.objetivoProteinasGramos(), datos.objetivoCarbohidratosGramos(),
				datos.objetivoGrasasGramos());
		ajustes.cambiarDatosPersonales(datos.estaturaCm(), datos.fechaNacimiento(), datos.sexo(), datos.nivelActividad(),
				datos.objetivoPeso());
	}

	public static AjustesSincronizados aSincronizados(Ajustes ajustes) {
		return new AjustesSincronizados(ajustes.getMetaKcalDiaria(), ajustes.getObjetivoProteinasGramos(),
				ajustes.getObjetivoCarbohidratosGramos(), ajustes.getObjetivoGrasasGramos(), ajustes.getEstaturaCm(),
				ajustes.getFechaNacimiento(), ajustes.getSexo(), ajustes.getNivelActividad(), ajustes.getObjetivoPeso(),
				ajustes.getModificadoEn());
	}
}
