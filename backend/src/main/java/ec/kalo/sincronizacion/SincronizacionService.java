package ec.kalo.sincronizacion;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.LongStream;

import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import ec.kalo.ajustes.AjustesSincronizados;
import ec.kalo.alimentos.ProductoSincronizado;
import ec.kalo.compartido.BloqueoDeVersiones;
import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.DatosInvalidosException;
import ec.kalo.compartido.Sincronizable;
import ec.kalo.peso.PesoSincronizado;
import ec.kalo.registro.ComidaSincronizada;
import ec.kalo.rutinas.RutinaSincronizada;
import ec.kalo.rutinas.SerieSincronizada;
import ec.kalo.sincronizacion.SincronizacionDtos.Cambios;
import ec.kalo.sincronizacion.SincronizacionDtos.RespuestaSincronizacion;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Junta lo que llega del iPhone con lo que hay en la Mac. No conoce las tablas: cada módulo hace lo suyo a través
 * de {@link Sincronizable}, y este servicio solo valida, ordena los pasos y arma la respuesta.
 */
@Service
class SincronizacionService {

	/** Diferencia de reloj que se tolera entre el iPhone y la Mac en las fechas que no pueden ser futuras. */
	static final Duration MARGEN_DE_RELOJ = Duration.ofMinutes(5);

	private final Validator validador = Validation.byDefaultProvider()
		.configure()
		.clockProvider(() -> Clock.offset(Clock.systemDefaultZone(), MARGEN_DE_RELOJ))
		.buildValidatorFactory()
		.getValidator();

	private final BloqueoDeVersiones bloqueo;
	private final EntityManager entityManager;
	private final Sincronizable<ComidaSincronizada> comidas;
	private final Sincronizable<PesoSincronizado> pesos;
	private final Sincronizable<RutinaSincronizada> rutinas;
	private final Sincronizable<SerieSincronizada> series;
	private final Sincronizable<ProductoSincronizado> productos;
	private final Sincronizable<AjustesSincronizados> ajustes;

	SincronizacionService(BloqueoDeVersiones bloqueo, EntityManager entityManager,
			Sincronizable<ComidaSincronizada> comidas, Sincronizable<PesoSincronizado> pesos,
			Sincronizable<RutinaSincronizada> rutinas, Sincronizable<SerieSincronizada> series,
			Sincronizable<ProductoSincronizado> productos, Sincronizable<AjustesSincronizados> ajustes) {
		this.bloqueo = bloqueo;
		this.entityManager = entityManager;
		this.comidas = comidas;
		this.pesos = pesos;
		this.rutinas = rutinas;
		this.series = series;
		this.productos = productos;
		this.ajustes = ajustes;
	}

	/**
	 * Todo o nada: valida todo antes de guardar, y una sola transacción hace que cualquier error deshaga lo
	 * guardado. El bloqueo se toma antes de guardar y de leer, y dura hasta confirmar.
	 */
	@Transactional
	RespuestaSincronizacion sincronizar(long desde, Cambios llegados) {
		validar(llegados);
		bloqueo.bloquear();

		comidas.aplicar(llegados.comidas());
		pesos.aplicar(llegados.pesos());
		rutinas.aplicar(llegados.rutinas());
		series.aplicar(llegados.series());
		productos.aplicar(llegados.productos());
		ajustes.aplicar(llegados.ajustes());
		// Escribe todo en la base y olvida las entidades en memoria, para releerlas con la versión que les puso.
		entityManager.flush();
		entityManager.clear();

		CambiosDesde<ComidaSincronizada> comidasCambiadas = comidas.cambiosDesde(desde);
		CambiosDesde<PesoSincronizado> pesosCambiados = pesos.cambiosDesde(desde);
		CambiosDesde<RutinaSincronizada> rutinasCambiadas = rutinas.cambiosDesde(desde);
		CambiosDesde<SerieSincronizada> seriesCambiadas = series.cambiosDesde(desde);
		CambiosDesde<ProductoSincronizado> productosCambiados = productos.cambiosDesde(desde);
		CambiosDesde<AjustesSincronizados> ajustesCambiados = ajustes.cambiosDesde(desde);
		long cursor = LongStream.of(desde, comidasCambiadas.versionMaxima(), pesosCambiados.versionMaxima(),
				rutinasCambiadas.versionMaxima(), seriesCambiadas.versionMaxima(), productosCambiados.versionMaxima(),
				ajustesCambiados.versionMaxima())
			.max()
			.getAsLong();
		return new RespuestaSincronizacion(cursor, new Cambios(comidasCambiadas.registros(), pesosCambiados.registros(),
				rutinasCambiadas.registros(), seriesCambiadas.registros(), productosCambiados.registros(),
				ajustesCambiados.registros()));
	}

	/** Junta los errores de todos los registros, con el formato {@code comidas[3]: mensaje}. */
	private void validar(Cambios llegados) {
		List<String> errores = new ArrayList<>();
		revisar("comidas", llegados.comidas(), errores);
		revisar("pesos", llegados.pesos(), errores);
		revisar("rutinas", llegados.rutinas(), errores);
		revisar("series", llegados.series(), errores);
		revisar("productos", llegados.productos(), errores);
		revisar("ajustes", llegados.ajustes(), errores);
		if (!errores.isEmpty()) {
			throw new DatosInvalidosException(String.join(" ", errores));
		}
	}

	private void revisar(String lista, List<?> registros, List<String> errores) {
		for (int i = 0; i < registros.size(); i++) {
			String prefijo = lista + "[" + i + "]: ";
			Object registro = registros.get(i);
			if (registro == null) {
				errores.add(prefijo + "está vacío.");
				continue;
			}
			validador.validate(registro)
				.stream()
				.map(ConstraintViolation::getMessage)
				.sorted()
				.forEach(mensaje -> errores.add(prefijo + mensaje));
		}
	}
}
