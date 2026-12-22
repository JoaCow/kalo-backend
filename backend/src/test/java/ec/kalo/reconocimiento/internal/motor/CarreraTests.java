package ec.kalo.reconocimiento.internal.motor;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import java.util.List;
import java.util.concurrent.CompletableFuture;

import org.junit.jupiter.api.Test;

/** La carrera entre los modelos de Gemini, con tareas que el test termina a mano. */
class CarreraTests {

	private final CompletableFuture<String> primera = new CompletableFuture<>();
	private final CompletableFuture<String> segunda = new CompletableFuture<>();
	private final CompletableFuture<Carrera.Ganador<String>> carrera = Carrera.primeraValida(List.of(primera, segunda));

	@Test
	void ganaLaPrimeraValidaYSeCancelaLaOtra() {
		segunda.complete("segunda");

		assertThat(carrera.join()).isEqualTo(new Carrera.Ganador<>(1, "segunda"));
		assertThat(primera).isCancelled();
	}

	@Test
	void siUnaFallaGanaLaOtra() {
		primera.completeExceptionally(new FalloDelMotor("503"));
		assertThat(carrera).isNotDone();

		segunda.complete("segunda");

		assertThat(carrera.join().valor()).isEqualTo("segunda");
	}

	@Test
	void siFallanTodasFallaConElUltimoError() {
		primera.completeExceptionally(new FalloDelMotor("primero"));
		segunda.completeExceptionally(new FalloDelMotor("segundo"));

		assertThatThrownBy(carrera::join).cause().isInstanceOf(FalloDelMotor.class).hasMessage("segundo");
	}

	@Test
	void cancelarLaCarreraCancelaTodas() {
		carrera.cancel(true);

		assertThat(primera).isCancelled();
		assertThat(segunda).isCancelled();
	}
}
