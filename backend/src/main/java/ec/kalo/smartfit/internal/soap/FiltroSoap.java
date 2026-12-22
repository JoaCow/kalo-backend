package ec.kalo.smartfit.internal.soap;

import java.io.IOException;

import jakarta.servlet.FilterChain;
import jakarta.servlet.ReadListener;
import jakarta.servlet.ServletException;
import jakarta.servlet.ServletInputStream;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletRequestWrapper;
import jakarta.servlet.http.HttpServletResponse;

import org.springframework.web.filter.OncePerRequestFilter;

/**
 * Delante del servlet de Spring-WS: entrega el WSDL también en {@code /ws/smartfit?wsdl} y no deja pasar mensajes de
 * más de 5 MB (un lote de 5.000 socios ocupa unos 2 MB), por CVE-2026-59349: un mensaje enorme no debe llegar al
 * parser de XML.
 */
class FiltroSoap extends OncePerRequestFilter {

	static final long BYTES_MAXIMOS = 5L * 1024 * 1024;
	static final String DEMASIADO_GRANDE = "El mensaje pasa de 5 MB: envía lotes más pequeños.";
	private static final String RUTA_DEL_SERVICIO = "/ws/smartfit";
	private static final String RUTA_DEL_WSDL = "/ws/smartfit.wsdl";

	@Override
	protected void doFilterInternal(HttpServletRequest peticion, HttpServletResponse respuesta, FilterChain cadena)
			throws ServletException, IOException {
		String ruta = peticion.getRequestURI().substring(peticion.getContextPath().length());
		if ("GET".equals(peticion.getMethod()) && RUTA_DEL_SERVICIO.equals(ruta) && peticion.getParameter("wsdl") != null) {
			peticion.getRequestDispatcher(RUTA_DEL_WSDL).forward(peticion, respuesta);
			return;
		}
		if (peticion.getContentLengthLong() > BYTES_MAXIMOS) {
			respuesta.sendError(HttpServletResponse.SC_REQUEST_ENTITY_TOO_LARGE, DEMASIADO_GRANDE);
			return;
		}
		cadena.doFilter(new ConLimite(peticion), respuesta);
	}

	/** Para los mensajes sin Content-Length (por partes): corta la lectura al pasar de 5 MB. */
	private static final class ConLimite extends HttpServletRequestWrapper {

		ConLimite(HttpServletRequest peticion) {
			super(peticion);
		}

		@Override
		public ServletInputStream getInputStream() throws IOException {
			ServletInputStream original = super.getInputStream();
			return new ServletInputStream() {

				private long leidos;

				@Override
				public int read() throws IOException {
					int dato = original.read();
					if (dato >= 0) {
						contar(1);
					}
					return dato;
				}

				@Override
				public int read(byte[] destino, int desde, int cantidad) throws IOException {
					int leidosAhora = original.read(destino, desde, cantidad);
					if (leidosAhora > 0) {
						contar(leidosAhora);
					}
					return leidosAhora;
				}

				private void contar(int bytes) throws IOException {
					leidos += bytes;
					if (leidos > BYTES_MAXIMOS) {
						throw new IOException(DEMASIADO_GRANDE);
					}
				}

				@Override
				public boolean isFinished() {
					return original.isFinished();
				}

				@Override
				public boolean isReady() {
					return original.isReady();
				}

				@Override
				public void setReadListener(ReadListener oyente) {
					original.setReadListener(oyente);
				}
			};
		}
	}
}
