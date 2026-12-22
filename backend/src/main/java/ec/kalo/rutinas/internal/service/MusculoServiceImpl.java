package ec.kalo.rutinas.internal.service;

import java.text.Collator;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;

import ec.kalo.rutinas.internal.dto.RutinasDtos.MusculoRespuesta;
import ec.kalo.rutinas.internal.entity.Musculo;
import ec.kalo.rutinas.internal.mapper.RutinaMapper;
import ec.kalo.rutinas.internal.repository.MusculoRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
class MusculoServiceImpl implements MusculoService {

	private final MusculoRepository repositorio;

	MusculoServiceImpl(MusculoRepository repositorio) {
		this.repositorio = repositorio;
	}

	/** Ordena en Java, igual que las rutinas: en esta Mac, PostgreSQL pone las tildes al final. */
	@Override
	@Transactional(readOnly = true)
	public List<MusculoRespuesta> listar() {
		Collator alfabeto = Collator.getInstance(Locale.of("es"));
		return repositorio.findAll()
			.stream()
			.sorted(Comparator.comparing(Musculo::getNombre, alfabeto))
			.map(RutinaMapper::aRespuesta)
			.toList();
	}

	@Override
	@Transactional(readOnly = true)
	public Set<String> codigos() {
		return repositorio.findAll().stream().map(Musculo::getCodigo).collect(Collectors.toSet());
	}
}
