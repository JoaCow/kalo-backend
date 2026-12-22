package ec.kalo.reconocimiento.internal.motor;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Component;
import tools.jackson.core.JacksonException;
import tools.jackson.databind.json.JsonMapper;

/**
 * Motor de respaldo: el modelo de Apple (Foundation Models) en esta Mac, a través del ejecutable
 * {@code reconocedor-apple} (ver su carpeta). Recibe solo la ruta de un archivo temporal que se borra siempre; no
 * pasa por una shell ni recibe texto del usuario. No da el punto de cada alimento.
 */
@Component
class AppleReconocedor implements Reconocedor {

	private static final Logger log = LoggerFactory.getLogger(AppleReconocedor.class);

	private final ExecutorService hilos = Executors.newVirtualThreadPerTaskExecutor();
	private final JsonMapper json = JsonMapper.shared();
	private final Path ejecutable;

	AppleReconocedor(
			@Value("${kalo.reconocedor-apple:reconocedor-apple/.build/release/reconocedor-apple}") Path ejecutable) {
		this.ejecutable = ejecutable.toAbsolutePath();
		if (!disponible()) {
			log.warn("No está el reconocedor de Apple en {}: compílalo con «swift build -c release» en "
					+ "backend/reconocedor-apple.", this.ejecutable);
		}
	}

	@Override
	public String fuente() {
		return "apple";
	}

	@Override
	public boolean disponible() {
		return Files.isExecutable(ejecutable);
	}

	/**
	 * Cancelar el resultado interrumpe la espera: el {@code finally} de {@link #ejecutar} destruye el proceso y
	 * borra la foto temporal en ese momento, sin esperar al límite.
	 */
	@Override
	public CompletableFuture<PlatoIa> reconocer(byte[] foto, Duration limite) {
		var resultado = new CompletableFuture<PlatoIa>();
		Future<?> tarea = hilos.submit(() -> {
			try {
				resultado.complete(ejecutar(foto, limite));
			}
			catch (RuntimeException fallo) {
				resultado.completeExceptionally(fallo);
			}
		});
		resultado.whenComplete((plato, error) -> {
			if (resultado.isCancelled()) {
				tarea.cancel(true);
			}
		});
		return resultado;
	}

	private PlatoIa ejecutar(byte[] foto, Duration limite) {
		Path temporal = null;
		Process proceso = null;
		try {
			temporal = Files.createTempFile("kalo-foto-", ".jpg");
			Files.write(temporal, foto);
			proceso = new ProcessBuilder(ejecutable.toString(), temporal.toString())
				.redirectError(ProcessBuilder.Redirect.DISCARD)
				.start();
			if (!proceso.waitFor(limite.toMillis(), TimeUnit.MILLISECONDS)) {
				throw new FalloDelMotor("Apple no respondió a tiempo");
			}
			if (proceso.exitValue() != 0) {
				throw new FalloDelMotor("Apple terminó con el código " + proceso.exitValue());
			}
			// La salida es un JSON de unos pocos KB: cabe en el búfer del proceso, así que se lee al final.
			String salida = new String(proceso.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
			PlatoIa plato = json.readValue(salida, PlatoIa.class);
			if (plato == null) {
				throw new FalloDelMotor("Apple devolvió un plato vacío");
			}
			return plato;
		}
		catch (JacksonException invalido) {
			throw new FalloDelMotor("Apple devolvió un JSON que no sirve", invalido);
		}
		catch (IOException error) {
			throw new FalloDelMotor("No se pudo ejecutar el reconocedor de Apple", error);
		}
		catch (InterruptedException interrumpido) {
			Thread.currentThread().interrupt();
			throw new FalloDelMotor("Se interrumpió el reconocedor de Apple", interrumpido);
		}
		finally {
			if (proceso != null) {
				proceso.destroyForcibly();
			}
			borrar(temporal);
		}
	}

	/** La foto no puede quedar en disco. */
	private static void borrar(Path temporal) {
		if (temporal == null) {
			return;
		}
		try {
			Files.deleteIfExists(temporal);
		}
		catch (IOException error) {
			log.error("No se pudo borrar la foto temporal {}", temporal, error);
		}
	}
}
