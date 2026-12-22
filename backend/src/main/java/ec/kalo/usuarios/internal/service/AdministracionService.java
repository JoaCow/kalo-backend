package ec.kalo.usuarios.internal.service;

import ec.kalo.usuarios.internal.dto.UsuariosDtos.UsuarioAdministrado;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

/** Lo que solo puede hacer el administrador (la seguridad ya revisó el rol). */
public interface AdministracionService {

	Page<UsuarioAdministrado> usuarios(Pageable pagina);
}
