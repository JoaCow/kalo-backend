package ec.kalo.reconocimiento.internal.controller;

import java.io.IOException;

import ec.kalo.compartido.DatosInvalidosException;
import ec.kalo.reconocimiento.ReconocimientoDtos.Reconocimiento;
import ec.kalo.reconocimiento.internal.service.ComidaNoReconocidaException;
import ec.kalo.reconocimiento.internal.service.ReconocimientoService;
import ec.kalo.reconocimiento.internal.service.ReglasReconocimiento;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestPart;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

/** Reconoce la comida de una foto: {@code multipart/form-data} con el campo {@code foto} (JPEG de 2 MB o menos). */
@RestController
@RequestMapping("/api/v1/reconocimiento")
class ReconocimientoController {

	private final ReconocimientoService servicio;

	ReconocimientoController(ReconocimientoService servicio) {
		this.servicio = servicio;
	}

	/** {@code required = false} para responder con un mensaje propio en español si falta la foto. */
	@PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
	Reconocimiento reconocer(@RequestPart(name = "foto", required = false) MultipartFile foto) throws IOException {
		if (foto == null || foto.isEmpty()) {
			throw new DatosInvalidosException(ReglasReconocimiento.FALTA_LA_FOTO);
		}
		if (foto.getSize() > ReglasReconocimiento.BYTES_MAXIMOS_FOTO) {
			throw new DatosInvalidosException(ReglasReconocimiento.FOTO_GRANDE);
		}
		return servicio.reconocer(foto.getBytes());
	}

	@ExceptionHandler(ComidaNoReconocidaException.class)
	ProblemDetail sinComida(ComidaNoReconocidaException excepcion) {
		return ProblemDetail.forStatusAndDetail(HttpStatus.UNPROCESSABLE_CONTENT, excepcion.getMessage());
	}
}
