package ec.kalo.reconocimiento.internal.motor;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.PosixFilePermissions;
import java.time.Duration;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Prueba el manejo del proceso con un script en vez del reconocedor real: el script anota la ruta de la foto y su
 * PID, y así se puede comprobar que el proceso muere y la foto se borra.
 */
class AppleReconocedorTests {

	private static final byte[] FOTO = { (byte) 0xFF, (byte) 0xD8, (byte) 0xFF, 0 };
	private static final Duration LIMITE = Duration.ofSeconds(20);

	@TempDir
	Path carpeta;

	@Test
	void alCancelarMataElProcesoYBorraLaFoto() throws Exception {
		AppleReconocedor motor = new AppleReconocedor(script("exec sleep 30"));

		CompletableFuture<PlatoIa> resultado = motor.reconocer(FOTO, LIMITE);
		Path foto = Path.of(esperarArchivo("ruta"));
		long pid = Long.parseLong(esperarArchivo("pid"));
		assertThat(foto).exists();

		resultado.cancel(true);

		esperarHasta(() -> ProcessHandle.of(pid).map(p -> !p.isAlive()).orElse(true) && !Files.exists(foto));
		assertThat(ProcessHandle.of(pid).filter(ProcessHandle::isAlive)).as("el proceso murió").isEmpty();
		assertThat(foto).as("la foto temporal se borró").doesNotExist();
	}

	@Test
	void leeLaSalidaYBorraLaFoto() throws Exception {
		AppleReconocedor motor = new AppleReconocedor(script(
				"printf '{\"plato\": \"Arroz\", \"alimentos\": [], \"puntajeSalud\": 7}'"));

		PlatoIa plato = motor.reconocer(FOTO, LIMITE).get(10, TimeUnit.SECONDS);

		assertThat(plato.plato()).isEqualTo("Arroz");
		assertThat(Path.of(esperarArchivo("ruta"))).doesNotExist();
	}

	/** Un ejecutable que guarda la ruta que recibe y su PID, y después hace {@code comando}. */
	private Path script(String comando) throws IOException {
		Path script = carpeta.resolve("reconocedor-falso");
		Files.writeString(script, "#!/bin/sh\necho \"$1\" > '" + carpeta.resolve("ruta") + "'\necho $$ > '"
				+ carpeta.resolve("pid") + "'\n" + comando + "\n");
		Files.setPosixFilePermissions(script, PosixFilePermissions.fromString("rwx------"));
		return script;
	}

	private String esperarArchivo(String nombre) throws Exception {
		Path archivo = carpeta.resolve(nombre);
		esperarHasta(() -> Files.exists(archivo) && sinFallo(() -> !Files.readString(archivo).isBlank()));
		return Files.readString(archivo).strip();
	}

	private static void esperarHasta(java.util.function.BooleanSupplier condicion) throws InterruptedException {
		long limite = System.nanoTime() + TimeUnit.SECONDS.toNanos(5);
		while (!condicion.getAsBoolean() && System.nanoTime() < limite) {
			Thread.sleep(20);
		}
	}

	private static boolean sinFallo(java.util.concurrent.Callable<Boolean> prueba) {
		try {
			return prueba.call();
		}
		catch (Exception noSePudo) {
			return false;
		}
	}
}
