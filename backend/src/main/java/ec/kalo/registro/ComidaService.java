package ec.kalo.registro;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import ec.kalo.compartido.RecursoNoEncontradoException;
import ec.kalo.registro.ComidaDtos.ComidaRespuesta;
import ec.kalo.registro.ComidaDtos.NuevaComida;
import ec.kalo.registro.ComidaDtos.ResumenDelDia;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** Reglas de negocio del registro de comidas. No sabe nada de HTTP. */
@Service
class ComidaService {

	private final ComidaRepository repositorio;

	ComidaService(ComidaRepository repositorio) {
		this.repositorio = repositorio;
	}

	@Transactional
	ComidaRespuesta registrar(NuevaComida datos) {
		LocalDateTime consumidaEn = datos.consumidaEn() != null ? datos.consumidaEn() : LocalDateTime.now();
		Comida comida = new Comida(datos.nombre(), datos.kcalPor100Gramos(), datos.gramos(), consumidaEn);
		return ComidaRespuesta.desde(repositorio.save(comida));
	}

	@Transactional(readOnly = true)
	ResumenDelDia resumenDe(LocalDate fecha) {
		List<ComidaRespuesta> comidas = repositorio
			.buscarEntre(fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay())
			.stream()
			.map(ComidaRespuesta::desde)
			.toList();
		double total = comidas.stream().mapToDouble(ComidaRespuesta::calorias).sum();
		return new ResumenDelDia(fecha, total, comidas);
	}

	@Transactional
	void borrar(long id) {
		repositorio.findByIdAndBorradoFalse(id)
			.orElseThrow(() -> new RecursoNoEncontradoException("No existe una comida con id " + id + "."))
			.borrar();
	}
}
