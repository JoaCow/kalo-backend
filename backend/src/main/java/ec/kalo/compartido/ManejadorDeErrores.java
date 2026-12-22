package ec.kalo.compartido;

import java.util.List;
import java.util.stream.Collectors;

import org.hibernate.exception.ConstraintViolationException;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.context.MessageSourceResolvable;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.springframework.http.HttpStatusCode;
import org.springframework.http.ProblemDetail;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.ErrorResponse;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.method.annotation.HandlerMethodValidationException;
import org.springframework.web.method.annotation.MethodArgumentTypeMismatchException;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

/** Convierte las excepciones en respuestas de error (RFC 9457) con mensajes en español. */
@RestControllerAdvice
class ManejadorDeErrores {

	private static final Logger log = LoggerFactory.getLogger(ManejadorDeErrores.class);
	static final String CHOCA_CON_LO_GUARDADO = "Los datos chocan con otros ya guardados (por ejemplo, un identificador "
			+ "repetido). Revisa lo que enviaste e intenta otra vez.";

	@ExceptionHandler(RecursoNoEncontradoException.class)
	ProblemDetail noEncontrado(RecursoNoEncontradoException excepcion) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, excepcion.getMessage());
	}

	@ExceptionHandler(DatosInvalidosException.class)
	ProblemDetail datosInvalidos(DatosInvalidosException excepcion) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, excepcion.getMessage());
	}

	@ExceptionHandler(ServicioExternoNoDisponibleException.class)
	ProblemDetail servicioExterno(ServicioExternoNoDisponibleException excepcion) {
		log.warn("Falló un servicio externo", excepcion);
		return ProblemDetail.forStatusAndDetail(HttpStatus.SERVICE_UNAVAILABLE, excepcion.getMessage());
	}

	@ExceptionHandler(ConflictoException.class)
	ProblemDetail conflicto(ConflictoException excepcion) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, excepcion.getMessage());
	}

	/**
	 * La base rechazó un dato repetido u otra restricción (por ejemplo, un id que ya usa otro registro). Ni la
	 * respuesta ni el log llevan el SQL, el nombre de la restricción ni los valores: pueden ser datos de salud.
	 */
	@ExceptionHandler({ DataIntegrityViolationException.class, ConstraintViolationException.class })
	ProblemDetail integridad(RuntimeException excepcion) {
		log.warn("La base rechazó un cambio por una restricción ({})", excepcion.getClass().getSimpleName());
		return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, CHOCA_CON_LO_GUARDADO);
	}

	/** Un archivo más grande que el tope de Spring (5 MB). El único archivo que recibe la API es la foto. */
	@ExceptionHandler(MaxUploadSizeExceededException.class)
	ProblemDetail archivoGrande(MaxUploadSizeExceededException excepcion) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, "La foto debe pesar 2 MB o menos.");
	}

	/** Errores de @Valid en el cuerpo JSON. */
	@ExceptionHandler(MethodArgumentNotValidException.class)
	ProblemDetail cuerpoInvalido(MethodArgumentNotValidException excepcion) {
		return datosInvalidos(excepcion.getBindingResult().getAllErrors());
	}

	/** Errores de validación en parámetros de la URL (p. ej. @Pattern en un @PathVariable). */
	@ExceptionHandler(HandlerMethodValidationException.class)
	ProblemDetail parametroInvalido(HandlerMethodValidationException excepcion) {
		return datosInvalidos(excepcion.getAllErrors());
	}

	@ExceptionHandler(MethodArgumentTypeMismatchException.class)
	ProblemDetail tipoIncorrecto(MethodArgumentTypeMismatchException excepcion) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
				"El parámetro «" + excepcion.getName() + "» no tiene un formato válido.");
	}

	@ExceptionHandler(HttpMessageNotReadableException.class)
	ProblemDetail jsonIlegible(HttpMessageNotReadableException excepcion) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST,
				"El cuerpo de la petición no es un JSON válido o tiene datos del tipo equivocado.");
	}

	/**
	 * Todo lo que no tiene un método propio arriba. Los errores de Spring (ruta inexistente, método no
	 * permitido…) implementan {@link ErrorResponse} y ya traen su código; cualquier otro es un fallo nuestro.
	 */
	@ExceptionHandler(Exception.class)
	ResponseEntity<ProblemDetail> cualquierOtro(Exception excepcion) {
		if (excepcion instanceof ErrorResponse error && error.getStatusCode().is4xxClientError()) {
			HttpStatusCode estado = error.getStatusCode();
			return ResponseEntity.status(estado)
				.headers(error.getHeaders())
				.body(ProblemDetail.forStatusAndDetail(estado, detalleSegun(estado)));
		}
		log.error("Error inesperado en la API", excepcion);
		return ResponseEntity.internalServerError()
			.body(ProblemDetail.forStatusAndDetail(HttpStatus.INTERNAL_SERVER_ERROR,
					"Ocurrió un error inesperado en el servidor. Intenta de nuevo."));
	}

	private static String detalleSegun(HttpStatusCode estado) {
		return switch (estado.value()) {
			case 404 -> "La ruta solicitada no existe.";
			case 405 -> "Esta ruta no admite ese método HTTP.";
			case 415 -> "Los datos deben enviarse en formato JSON.";
			default -> "La petición no es válida.";
		};
	}

	private static ProblemDetail datosInvalidos(List<? extends MessageSourceResolvable> errores) {
		String detalle = errores.stream()
			.map(MessageSourceResolvable::getDefaultMessage)
			.sorted()
			.collect(Collectors.joining(" "));
		return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, detalle);
	}
}
