package br.weti.inscricoes.servico;

import br.weti.inscricoes.dominio.Atividade;
import br.weti.inscricoes.dominio.Inscricao;
import br.weti.inscricoes.dominio.Participante;
import br.weti.inscricoes.dominio.StatusInscricao;
import br.weti.inscricoes.repositorio.InscricaoRepository;
import org.springframework.stereotype.Component;

import java.util.List;

/**
 * Regras que uma nova inscrição precisa respeitar, independentemente de haver vaga.
 */
@Component
public class ValidadorInscricao {

    /** Máximo de inscrições confirmadas por participante (regra herdada do sistema legado). */
    static final int LIMITE_INSCRICOES_POR_PARTICIPANTE = 4;

    private final InscricaoRepository inscricaoRepository;

    public ValidadorInscricao(InscricaoRepository inscricaoRepository) {
        this.inscricaoRepository = inscricaoRepository;
    }

    /**
     * @throws RegraNegocioException se o participante já está na atividade (confirmado ou em
     *                               espera), atingiu o limite de inscrições ou tem choque de horário
     */
    public void validar(Participante participante, Atividade atividade) {
        if (inscricaoRepository.existsByParticipanteIdAndAtividadeIdAndStatusIn(participante.getId(),
                atividade.getId(), List.of(StatusInscricao.CONFIRMADA, StatusInscricao.LISTA_ESPERA))) {
            throw new RegraNegocioException("Participante já inscrito nesta atividade");
        }

        List<Inscricao> confirmadas = inscricaoRepository.findByParticipanteIdAndStatus(
                participante.getId(), StatusInscricao.CONFIRMADA);

        if (confirmadas.size() >= LIMITE_INSCRICOES_POR_PARTICIPANTE) {
            throw new RegraNegocioException("Limite de inscrições atingido");
        }

        confirmadas.stream()
                .map(Inscricao::getAtividade)
                .filter(atividade::conflitaCom)
                .findFirst()
                .ifPresent(outra -> {
                    throw new RegraNegocioException("Conflito de horário com a atividade " + outra.getTitulo());
                });
    }
}
