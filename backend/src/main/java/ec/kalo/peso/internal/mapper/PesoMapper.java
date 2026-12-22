package ec.kalo.peso.internal.mapper;

import ec.kalo.peso.PesoSincronizado;
import ec.kalo.peso.internal.dto.PesoDtos.PesoRespuesta;
import ec.kalo.peso.internal.entity.RegistroPeso;

/** Convierte entre la entidad {@link RegistroPeso} y los DTO del módulo. */
public final class PesoMapper {

	private PesoMapper() {
	}

	public static RegistroPeso nuevo(PesoSincronizado datos) {
		return new RegistroPeso(datos.id(), datos.kilos(), datos.fecha(), datos.modificadoEn(), datos.borrado());
	}

	public static void actualizar(RegistroPeso registro, PesoSincronizado datos) {
		registro.actualizar(datos.kilos(), datos.fecha(), datos.modificadoEn(), datos.borrado());
	}

	public static PesoSincronizado aSincronizado(RegistroPeso registro) {
		return new PesoSincronizado(registro.getUuid(), registro.getKilos(), registro.getFecha(),
				registro.getModificadoEn(), registro.isBorrado());
	}

	public static PesoRespuesta aRespuesta(RegistroPeso registro) {
		return new PesoRespuesta(registro.getId(), registro.getKilos(), registro.getFecha());
	}
}
