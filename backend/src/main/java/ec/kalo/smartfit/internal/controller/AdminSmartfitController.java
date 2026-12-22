package ec.kalo.smartfit.internal.controller;

import java.util.List;

import ec.kalo.compartido.Paginacion;
import ec.kalo.smartfit.ResumenDeCarga;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.DetalleDeCarga;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.ErrorDeFila;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.SocioRespuesta;
import ec.kalo.smartfit.internal.service.CargaService;
import ec.kalo.smartfit.internal.service.SocioService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * Las cargas de SmartFit y sus socios, para el administrador (la matriz de permisos solo deja pasar al rol ADMIN).
 * Todo paginado en el servidor, con el total en {@code X-Total-Count}.
 */
@RestController
@RequestMapping("/api/v1/admin")
class AdminSmartfitController {

	private final CargaService cargas;
	private final SocioService socios;

	AdminSmartfitController(CargaService cargas, SocioService socios) {
		this.cargas = cargas;
		this.socios = socios;
	}

	/** De la más reciente a la más antigua. */
	@GetMapping("/cargas")
	ResponseEntity<List<ResumenDeCarga>> cargas(@RequestParam(required = false) Integer pagina,
			@RequestParam(required = false) Integer tamano) {
		return Paginacion.respuesta(cargas.listar(Paginacion.pedir(pagina, tamano, Sort.unsorted())));
	}

	/** La carga con una página de sus errores, por número de línea; {@code X-Total-Count} es el total de errores. */
	@GetMapping("/cargas/{id}")
	ResponseEntity<DetalleDeCarga> carga(@PathVariable long id, @RequestParam(required = false) Integer pagina,
			@RequestParam(required = false) Integer tamano) {
		Page<ErrorDeFila> errores = cargas.errores(id, Paginacion.pedir(pagina, tamano, Sort.unsorted()));
		return ResponseEntity.ok()
			.header(Paginacion.CABECERA_TOTAL, String.valueOf(errores.getTotalElements()))
			.body(new DetalleDeCarga(cargas.consultar(id, 0).carga(), errores.getContent()));
	}

	/** {@code buscar}: la cédula (10 dígitos) o el comienzo del nombre. Ordenados por nombre. */
	@GetMapping("/socios")
	ResponseEntity<List<SocioRespuesta>> socios(@RequestParam(required = false) String buscar,
			@RequestParam(required = false) Integer pagina, @RequestParam(required = false) Integer tamano) {
		return Paginacion.respuesta(socios.buscar(buscar, Paginacion.pedir(pagina, tamano, Sort.unsorted())));
	}
}
