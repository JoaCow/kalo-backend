package ec.kalo.registro.internal.mapper;

import ec.kalo.registro.ComidaSincronizada;
import ec.kalo.registro.internal.dto.ComidaDtos.ComidaRespuesta;
import ec.kalo.registro.internal.entity.Comida;

/** Convierte entre la entidad {@link Comida} y los DTO del módulo. */
public final class ComidaMapper {

	private ComidaMapper() {
	}

	public static Comida nueva(ComidaSincronizada datos) {
		Comida comida = new Comida(datos.id());
		actualizar(comida, datos);
		return comida;
	}

	public static void actualizar(Comida comida, ComidaSincronizada datos) {
		comida.actualizar(datos.nombre(), datos.kcalPor100Gramos(), datos.gramos(), datos.consumidaEn(),
				datos.modificadoEn(), datos.borrado());
		comida.ponerProductoYMacros(datos.codigoBarras(), datos.proteinasPor100Gramos(),
				datos.carbohidratosPor100Gramos(), datos.grasasPor100Gramos());
	}

	public static ComidaSincronizada aSincronizada(Comida comida) {
		return new ComidaSincronizada(comida.getUuid(), comida.getNombre(), comida.getCodigoBarras(),
				comida.getKcalPor100Gramos(), comida.getProteinasPor100Gramos(), comida.getCarbohidratosPor100Gramos(),
				comida.getGrasasPor100Gramos(), comida.getGramos(), comida.getConsumidaEn(), comida.getModificadoEn(),
				comida.isBorrado());
	}

	public static ComidaRespuesta aRespuesta(Comida comida) {
		return new ComidaRespuesta(comida.getId(), comida.getNombre(), comida.getKcalPor100Gramos(), comida.getGramos(),
				comida.calorias(), comida.getConsumidaEn(), comida.getCodigoBarras());
	}
}
