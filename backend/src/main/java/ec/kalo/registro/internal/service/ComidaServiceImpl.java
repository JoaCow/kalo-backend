package ec.kalo.registro.internal.service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

import ec.kalo.alimentos.AlimentosApi;
import ec.kalo.compartido.CambiosDesde;
import ec.kalo.compartido.DatosInvalidosException;
import ec.kalo.compartido.RecursoNoEncontradoException;
import ec.kalo.compartido.UsuarioActual;
import ec.kalo.registro.ComidaSincronizada;
import ec.kalo.registro.RegistroApi;
import ec.kalo.registro.internal.dto.ComidaDtos.ComidaRespuesta;
import ec.kalo.registro.internal.dto.ComidaDtos.NuevaComida;
import ec.kalo.registro.internal.dto.ComidaDtos.ResumenDelDia;
import ec.kalo.registro.internal.entity.Comida;
import ec.kalo.registro.internal.mapper.ComidaMapper;
import ec.kalo.registro.internal.repository.ComidaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * El servicio del módulo: atiende al controlador y es también la puerta {@link RegistroApi}. Del módulo de
 * alimentos solo usa su puerta, {@link AlimentosApi}.
 */
@Service
class ComidaServiceImpl implements ComidaService, RegistroApi {

	private final ComidaRepository repositorio;
	private final AlimentosApi alimentos;

	ComidaServiceImpl(ComidaRepository repositorio, AlimentosApi alimentos) {
		this.repositorio = repositorio;
		this.alimentos = alimentos;
	}

	@Override
	@Transactional
	public ComidaRespuesta registrar(NuevaComida datos) {
		LocalDateTime consumidaEn = datos.consumidaEn() != null ? datos.consumidaEn() : LocalDateTime.now();
		comprobarProducto(datos.codigoBarras());
		Comida comida = new Comida(datos.nombre(), datos.kcalPor100Gramos(), datos.gramos(), consumidaEn,
				datos.codigoBarras());
		return ComidaMapper.aRespuesta(repositorio.save(comida));
	}

	@Override
	@Transactional(readOnly = true)
	public ResumenDelDia resumenDe(LocalDate fecha) {
		List<ComidaRespuesta> comidas = repositorio
			.buscarEntre(UsuarioActual.id(), fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay())
			.stream()
			.map(ComidaMapper::aRespuesta)
			.toList();
		double total = comidas.stream().mapToDouble(ComidaRespuesta::calorias).sum();
		return new ResumenDelDia(fecha, total, comidas);
	}

	@Override
	@Transactional(readOnly = true)
	public Page<ComidaRespuesta> pagina(LocalDate fecha, Pageable pagina) {
		Page<Comida> comidas = fecha == null ? repositorio.buscarNoBorradas(UsuarioActual.id(), pagina)
				: repositorio.buscarNoBorradasEntre(UsuarioActual.id(), fecha.atStartOfDay(), fecha.plusDays(1).atStartOfDay(), pagina);
		return comidas.map(ComidaMapper::aRespuesta);
	}

	/** Si no viene {@code consumidaEn}, se conserva la que tenía. */
	@Override
	@Transactional
	public ComidaRespuesta editar(long id, NuevaComida datos) {
		Comida comida = buscar(id);
		comprobarProducto(datos.codigoBarras());
		comida.editar(datos.nombre(), datos.kcalPor100Gramos(), datos.gramos(),
				datos.consumidaEn() != null ? datos.consumidaEn() : comida.getConsumidaEn(), datos.codigoBarras());
		return ComidaMapper.aRespuesta(comida);
	}

	@Override
	@Transactional
	public void borrar(long id) {
		buscar(id).borrar();
	}

	private Comida buscar(long id) {
		return repositorio.findByIdAndUsuarioIdAndBorradoFalse(id, UsuarioActual.id())
			.orElseThrow(() -> new RecursoNoEncontradoException("No existe una comida con id " + id + "."));
	}

	private void comprobarProducto(String codigoBarras) {
		if (codigoBarras != null && !alimentos.existeProductoPropio(codigoBarras)) {
			throw new DatosInvalidosException(AlimentosApi.productoInexistente(codigoBarras));
		}
	}

	@Override
	@Transactional
	public void aplicarComidas(List<ComidaSincronizada> comidas) {
		for (ComidaSincronizada llegada : comidas) {
			repositorio.findByUuidAndUsuarioId(llegada.id(), UsuarioActual.id()).ifPresentOrElse(guardada -> {
				if (llegada.modificadoEn().isAfter(guardada.getModificadoEn())) {
					ComidaMapper.actualizar(guardada, llegada);
				}
				else {
					repositorio.reenviar(guardada.getId());
				}
			}, () -> repositorio.save(ComidaMapper.nueva(llegada)));
		}
	}

	@Override
	@Transactional
	public CambiosDesde<ComidaSincronizada> comidasDesde(long version) {
		List<Comida> cambiadas = repositorio.findByUsuarioIdAndVersionGreaterThanOrderByVersion(UsuarioActual.id(), version);
		return new CambiosDesde<>(cambiadas.stream().map(ComidaMapper::aSincronizada).toList(),
				cambiadas.stream().mapToLong(Comida::getVersion).max().orElse(version));
	}
}
