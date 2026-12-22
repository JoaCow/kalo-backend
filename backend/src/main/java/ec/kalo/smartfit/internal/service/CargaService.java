package ec.kalo.smartfit.internal.service;

import java.util.List;

import ec.kalo.smartfit.ResumenDeCarga;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.DetalleDeCarga;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.ErrorDeFila;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.FilaSocio;
import ec.kalo.smartfit.internal.dto.SmartfitDtos.ResultadoDeLote;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Las cargas masivas de socios: recibir lotes (SOAP) y consultarlas (SOAP y REST). */
public interface CargaService {

	/** Lo más que puede traer un lote. */
	int LOTE_MAXIMO = 5000;
	/** Cuántos errores devuelve {@code consultarCarga} por SOAP. */
	int ERRORES_EN_LA_CONSULTA = 100;

	/**
	 * Valida y guarda un lote, en una sola transacción. Sin {@code cargaId} crea la carga. Las filas malas se rechazan
	 * con su línea y los duplicados se cuentan; ninguno de los dos detiene el lote. {@code ultimo} cierra la carga.
	 * {@link LoteInvalidoException} si el lote entero no sirve.
	 */
	ResultadoDeLote procesarLote(Long cargaId, int numeroLote, boolean ultimo, String enviadoPor, List<FilaSocio> filas);

	/** La carga con sus primeros errores; 404 (o Fault, por SOAP) si no existe. */
	DetalleDeCarga consultar(long cargaId, int errores);

	Page<ResumenDeCarga> listar(Pageable pagina);

	/** Una página de los errores de una carga, por número de línea. */
	Page<ErrorDeFila> errores(long cargaId, Pageable pagina);
}
