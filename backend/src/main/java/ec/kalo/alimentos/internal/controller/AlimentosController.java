package ec.kalo.alimentos.internal.controller;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Pattern;

import ec.kalo.alimentos.internal.dto.AlimentosDtos;
import ec.kalo.alimentos.internal.dto.AlimentosDtos.DatosProducto;
import ec.kalo.alimentos.internal.dto.Producto;
import ec.kalo.alimentos.internal.service.CatalogoService;
import ec.kalo.compartido.RecursoNoEncontradoException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Solo traduce HTTP ↔ DTO; las reglas están en {@link CatalogoService}. */
@RestController
@RequestMapping("/api/v1/alimentos")
class AlimentosController {

	private final CatalogoService catalogo;

	AlimentosController(CatalogoService catalogo) {
		this.catalogo = catalogo;
	}

	@GetMapping("/{codigoBarras}")
	Producto buscarPorCodigoBarras(@PathVariable @Pattern(regexp = AlimentosDtos.PATRON_CODIGO_BARRAS,
			message = AlimentosDtos.CODIGO_INVALIDO) String codigoBarras) {
		return catalogo.buscarPorCodigoBarras(codigoBarras)
			.orElseThrow(() -> new RecursoNoEncontradoException(
					"No se encontró el producto " + codigoBarras + " o no tiene calorías registradas."));
	}

	/** Guarda el producto en el catálogo propio, o lo reemplaza si ya estaba. */
	@PutMapping("/{codigoBarras}")
	Producto guardar(@PathVariable @Pattern(regexp = AlimentosDtos.PATRON_CODIGO_BARRAS,
			message = AlimentosDtos.CODIGO_INVALIDO) String codigoBarras, @Valid @RequestBody DatosProducto datos) {
		return catalogo.guardar(codigoBarras, datos);
	}
}
