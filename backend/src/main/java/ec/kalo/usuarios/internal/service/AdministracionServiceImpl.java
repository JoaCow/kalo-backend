package ec.kalo.usuarios.internal.service;

import ec.kalo.usuarios.internal.dto.UsuariosDtos.UsuarioAdministrado;
import ec.kalo.usuarios.internal.mapper.UsuarioMapper;
import ec.kalo.usuarios.internal.repository.UsuarioRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class AdministracionServiceImpl implements AdministracionService {

	private final UsuarioRepository repositorio;

	AdministracionServiceImpl(UsuarioRepository repositorio) {
		this.repositorio = repositorio;
	}

	@Override
	@Transactional(readOnly = true)
	public Page<UsuarioAdministrado> usuarios(Pageable pagina) {
		return repositorio.findAll(pagina).map(UsuarioMapper::aAdministrado);
	}
}
