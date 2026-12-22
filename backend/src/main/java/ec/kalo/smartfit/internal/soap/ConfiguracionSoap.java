package ec.kalo.smartfit.internal.soap;

import org.springframework.boot.web.servlet.FilterRegistrationBean;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.io.ClassPathResource;
import org.springframework.ws.wsdl.wsdl11.SimpleWsdl11Definition;

/**
 * Publica el WSDL escrito a mano ({@code resources/wsdl/smartfit.wsdl}). El servlet de Spring-WS lo sirve en
 * {@code /ws/smartfit.wsdl} por el nombre del bean; {@link FiltroSoap} también lo entrega en
 * {@code /ws/smartfit?wsdl} y limita el tamaño de los mensajes.
 */
@Configuration
class ConfiguracionSoap {

	static final String ESPACIO = "http://kalo.ec/smartfit";

	@Bean(name = "smartfit")
	SimpleWsdl11Definition smartfit() {
		return new SimpleWsdl11Definition(new ClassPathResource("wsdl/smartfit.wsdl"));
	}

	@Bean
	FilterRegistrationBean<FiltroSoap> filtroSoap() {
		var registro = new FilterRegistrationBean<>(new FiltroSoap());
		registro.addUrlPatterns("/ws/*");
		return registro;
	}
}
