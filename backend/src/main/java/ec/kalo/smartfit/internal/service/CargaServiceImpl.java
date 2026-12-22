package ec.kalo.smartfit.internal.service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import ec.kalo.compartido.RecursoNoEncontradoException;
import ec.kalo.smartfit.ResumenDeCarga;
import ec.kalo.smartfit.SmartfitApi;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.DetalleDeCarga;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.ErrorDeFila;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.FilaSocio;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.ResultadoDeFila;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.ResultadoDeLote;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.SocioValido;
import ec.kalo.smartfit.internal.repository.CargaRepository;
import ec.kalo.smartfit.internal.repository.SedeRepository;
import ec.kalo.smartfit.internal.repository.SocioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/** El servicio de cargas: atiende al endpoint SOAP y al controlador REST, y es también la puerta {@link SmartfitApi}. */
@Service
class CargaServiceImpl implements CargaService, SmartfitApi {

	static final String SISTEMA_ORIGEN = "smartfit";

	private final CargaRepository cargas;
	private final SocioRepository socios;
	private final SedeRepository sedes;
	private final SocioService validacion;

	CargaServiceImpl(CargaRepository cargas, SocioRepository socios, SedeRepository sedes, SocioService validacion) {
		this.cargas = cargas;
		this.socios = socios;
		this.sedes = sedes;
		this.validacion = validacion;
	}

	@Override
	@Transactional
	public ResultadoDeLote procesarLote(Long cargaId, int numeroLote, boolean ultimo, String enviadoPor,
			List<FilaSocio> filas) {
		revisarLote(numeroLote, filas);
		long id = cargaId == null ? cargas.crear(SISTEMA_ORIGEN, enviadoPor) : cargaAbierta(cargaId);
		Map<String, Long> codigosDeSedes = sedes.porCodigo();
		List<SocioValido> validos = new ArrayList<>(filas.size());
		List<ErrorDeFila> errores = new ArrayList<>();
		for (FilaSocio fila : filas) {
			ResultadoDeFila resultado = validacion.validar(fila, codigosDeSedes);
			if (resultado.esValida()) {
				validos.add(resultado.socio());
			}
			else {
				errores.add(resultado.error());
			}
		}
		int insertadas = socios.insertar(id, validos);
		int duplicadas = validos.size() - insertadas;
		cargas.registrarErrores(id, errores);
		cargas.sumar(id, filas.size(), insertadas, duplicadas, errores.size(), ultimo);
		return new ResultadoDeLote(id, insertadas, duplicadas, errores.size(), errores);
	}

	@Override
	@Transactional(readOnly = true)
	public DetalleDeCarga consultar(long cargaId, int errores) {
		return new DetalleDeCarga(existente(cargaId), cargas.errores(cargaId, errores, 0));
	}

	@Override
	@Transactional(readOnly = true)
	public Page<ResumenDeCarga> listar(Pageable pagina) {
		return new PageImpl<>(cargas.listar(pagina.getPageSize(), pagina.getOffset()), pagina, cargas.contar());
	}

	@Override
	@Transactional(readOnly = true)
	public Page<ErrorDeFila> errores(long cargaId, Pageable pagina) {
		existente(cargaId);
		return new PageImpl<>(cargas.errores(cargaId, pagina.getPageSize(), pagina.getOffset()), pagina,
				cargas.contarErrores(cargaId));
	}

	@Override
	@Transactional(readOnly = true)
	public Optional<ResumenDeCarga> carga(long id) {
		return cargas.buscar(id);
	}

	/** Lo que hace inservible a un lote entero; una fila mala no, esa solo se rechaza. */
	private static void revisarLote(int numeroLote, List<FilaSocio> filas) {
		if (numeroLote < 1) {
			throw new LoteInvalidoException("El número de lote debe ser 1 o mayor.");
		}
		if (filas == null || filas.isEmpty()) {
			throw new LoteInvalidoException("El lote está vacío: envía al menos un socio.");
		}
		if (filas.size() > LOTE_MAXIMO) {
			throw new LoteInvalidoException("El lote trae " + filas.size() + " socios; el máximo es " + LOTE_MAXIMO + ".");
		}
	}

	private long cargaAbierta(long cargaId) {
		ResumenDeCarga carga = cargas.buscar(cargaId)
			.orElseThrow(() -> new LoteInvalidoException("La carga " + cargaId + " no existe."));
		if (CargaRepository.TERMINADA.equals(carga.estado())) {
			throw new LoteInvalidoException("La carga " + cargaId + " ya terminó: empieza otra sin cargaId.");
		}
		return cargaId;
	}

	private ResumenDeCarga existente(long cargaId) {
		return cargas.buscar(cargaId)
			.orElseThrow(() -> new RecursoNoEncontradoException("No existe la carga " + cargaId + "."));
	}
}
