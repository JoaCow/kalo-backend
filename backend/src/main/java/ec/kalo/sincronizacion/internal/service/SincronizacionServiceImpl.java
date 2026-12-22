package ec.kalo.sincronizacion.internal.service;

import java.time.Clock;
import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.LongStream;

import jakarta.persistence.EntityManager;
import jakarta.validation.ConstraintViolation;
import jakarta.validation.Validation;
import jakarta.validation.Validator;

import ec.kalo.ajustes.AjustesApi;
import ec.kalo.ajustes.AjustesSincronizados;
import ec.kalo.alimentos.AlimentosApi;
import ec.kalo.alimentos.ProductoSincronizado;
import ec.kalo.compartido.BloqueoDeVersiones;
import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.DatosInvalidosException;
import ec.kalo.compartido.LimitesAlimento;
import ec.kalo.peso.PesoApi;
import ec.kalo.peso.PesoSincronizado;
import ec.kalo.registro.ComidaSincronizada;
import ec.kalo.registro.RegistroApi;
import ec.kalo.rutinas.EjercicioSincronizado;
import ec.kalo.rutinas.MusculoSincronizado;
import ec.kalo.rutinas.RutinaSincronizada;
import ec.kalo.rutinas.RutinasApi;
import ec.kalo.rutinas.SerieSincronizada;
import ec.kalo.sincronizacion.SincronizacionApi;
import ec.kalo.sincronizacion.SincronizacionDtos.Cambios;
import ec.kalo.sincronizacion.SincronizacionDtos.RespuestaSincronizacion;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Junta lo que llega del iPhone con lo que hay en la Mac. No conoce las tablas ni las clases internas de nadie:
 * llama solo a la puerta de cada módulo ({@link AlimentosApi}, {@link RegistroApi}, {@link PesoApi},
 * {@link RutinasApi} y {@link AjustesApi}); este servicio solo valida, ordena los pasos y arma la respuesta. Es
 * también la puerta {@link SincronizacionApi} de este módulo.
 */
@Service
class SincronizacionServiceImpl implements SincronizacionService, SincronizacionApi {

	/** Diferencia de reloj que se tolera entre el iPhone y la Mac en las fechas que no pueden ser futuras. */
	static final Duration MARGEN_DE_RELOJ = Duration.ofMinutes(5);

	/** El comienzo de una ruta de validación como "ejercicios[2].nombre". */
	private static final Pattern ELEMENTO_DE_LISTA = Pattern.compile("(\\w+\\[\\d+\\])\\.");

	private final Validator validador = Validation.byDefaultProvider()
		.configure()
		.clockProvider(() -> Clock.offset(Clock.systemDefaultZone(), MARGEN_DE_RELOJ))
		.buildValidatorFactory()
		.getValidator();

	private final BloqueoDeVersiones bloqueo;
	private final EntityManager entityManager;
	private final AlimentosApi alimentos;
	private final RegistroApi registro;
	private final PesoApi peso;
	private final RutinasApi rutinas;
	private final AjustesApi ajustes;

	SincronizacionServiceImpl(BloqueoDeVersiones bloqueo, EntityManager entityManager, AlimentosApi alimentos,
			RegistroApi registro, PesoApi peso, RutinasApi rutinas, AjustesApi ajustes) {
		this.bloqueo = bloqueo;
		this.entityManager = entityManager;
		this.alimentos = alimentos;
		this.registro = registro;
		this.peso = peso;
		this.rutinas = rutinas;
		this.ajustes = ajustes;
	}

	/**
	 * Todo o nada: valida todo antes de guardar, y una sola transacción hace que cualquier error deshaga lo
	 * guardado. El bloqueo se toma antes de guardar y de leer, y dura hasta confirmar.
	 */
	@Override
	@Transactional
	public RespuestaSincronizacion sincronizar(long desde, Cambios llegados) {
		validar(llegados);
		bloqueo.bloquear();

		// Los productos van primero y se escriben ya: las comidas que llegan pueden apuntar a ellos (clave foránea).
		alimentos.aplicarProductos(llegados.productos());
		entityManager.flush();
		registro.aplicarComidas(llegados.comidas());
		peso.aplicarPesos(llegados.pesos());
		rutinas.aplicarRutinas(llegados.rutinas());
		rutinas.aplicarSeries(llegados.series());
		ajustes.aplicarAjustes(llegados.ajustes());
		// Escribe todo en la base y olvida las entidades en memoria, para releerlas con la versión que les puso.
		entityManager.flush();
		entityManager.clear();

		CambiosDesde<ComidaSincronizada> comidasCambiadas = registro.comidasDesde(desde);
		CambiosDesde<PesoSincronizado> pesosCambiados = peso.pesosDesde(desde);
		CambiosDesde<RutinaSincronizada> rutinasCambiadas = rutinas.rutinasDesde(desde);
		CambiosDesde<SerieSincronizada> seriesCambiadas = rutinas.seriesDesde(desde);
		CambiosDesde<ProductoSincronizado> productosCambiados = alimentos.productosDesde(desde);
		CambiosDesde<AjustesSincronizados> ajustesCambiados = ajustes.ajustesDesde(desde);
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
		revisarProductosDeLasComidas(llegados, errores);
		revisarMusculosDeLasRutinas(llegados.rutinas(), errores);
		if (!errores.isEmpty()) {
			throw new DatosInvalidosException(String.join(" ", errores));
		}
	}

	/** Cada comida con código de barras debe apuntar a un producto del catálogo, o a uno que llega en esta misma petición. */
	private void revisarProductosDeLasComidas(Cambios llegados, List<String> errores) {
		Set<String> llegan = llegados.productos().stream()
			.filter(Objects::nonNull)
			.map(ProductoSincronizado::codigoBarras)
			.collect(Collectors.toSet());
		for (int i = 0; i < llegados.comidas().size(); i++) {
			ComidaSincronizada comida = llegados.comidas().get(i);
			String codigo = comida == null ? null : comida.codigoBarras();
			if (codigo != null && codigo.matches(LimitesAlimento.PATRON_CODIGO_BARRAS) && !llegan.contains(codigo)
					&& !alimentos.existeProductoPropio(codigo)) {
				errores.add("comidas[" + i + "]: " + AlimentosApi.productoInexistente(codigo));
			}
		}
	}

	/** Cada músculo de un ejercicio debe estar en el catálogo de músculos. */
	private void revisarMusculosDeLasRutinas(List<RutinaSincronizada> llegadas, List<String> errores) {
		if (llegadas.isEmpty()) {
			return;
		}
		Set<String> conocidos = rutinas.codigosDeMusculos();
		for (int i = 0; i < llegadas.size(); i++) {
			RutinaSincronizada rutina = llegadas.get(i);
			List<EjercicioSincronizado> ejercicios = rutina == null ? null : rutina.ejercicios();
			for (int j = 0; ejercicios != null && j < ejercicios.size(); j++) {
				EjercicioSincronizado ejercicio = ejercicios.get(j);
				if (ejercicio == null || ejercicio.musculos() == null) {
					continue;
				}
				String prefijo = "rutinas[" + i + "].ejercicios[" + j + "]: ";
				ejercicio.musculos().stream()
					.filter(Objects::nonNull)
					.map(MusculoSincronizado::musculo)
					.filter(codigo -> codigo != null && !codigo.isBlank() && !conocidos.contains(codigo))
					.distinct()
					.forEach(codigo -> errores.add(prefijo + RutinasApi.musculoInexistente(codigo)));
			}
		}
	}

	private void revisar(String lista, List<?> registros, List<String> errores) {
		for (int i = 0; i < registros.size(); i++) {
			String prefijo = lista + "[" + i + "]";
			Object registro = registros.get(i);
			if (registro == null) {
				errores.add(prefijo + ": está vacío.");
				continue;
			}
			validador.validate(registro)
				.stream()
				.map(violacion -> prefijo + elementoInterno(violacion) + ": " + violacion.getMessage())
				.sorted()
				.forEach(errores::add);
		}
	}

	/**
	 * Si el error es de un elemento de una lista interna (por ejemplo, el ejercicio 2 de una rutina), devuelve
	 * ".ejercicios[2]", para que el mensaje diga {@code rutinas[0].ejercicios[2]: …}; si no, nada.
	 */
	private static String elementoInterno(ConstraintViolation<?> violacion) {
		Matcher elemento = ELEMENTO_DE_LISTA.matcher(violacion.getPropertyPath().toString());
		return elemento.lookingAt() ? "." + elemento.group(1) : "";
	}
}
