package br.weti.inscricoes.servico;

import br.weti.inscricoes.dominio.Participante;
import br.weti.inscricoes.repositorio.ParticipanteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
public class ParticipanteService {

    private final ParticipanteRepository repository;

    public ParticipanteService(ParticipanteRepository repository) {
        this.repository = repository;
    }

    @Transactional
    public Participante cadastrar(String nome, String email, String instituicao) {
        String emailNormalizado = email.trim().toLowerCase(Locale.ROOT);
        if (repository.findByEmail(emailNormalizado).isPresent()) {
            throw new RegraNegocioException("Já existe participante com o e-mail " + emailNormalizado);
        }
        return repository.save(new Participante(nome.trim(), emailNormalizado, instituicao));
    }

    public Participante buscar(Long id) {
        return repository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Participante " + id + " não encontrado"));
    }
}
