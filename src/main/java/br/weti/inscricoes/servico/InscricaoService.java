package br.weti.inscricoes.servico;

import br.weti.inscricoes.dominio.Atividade;
import br.weti.inscricoes.dominio.Inscricao;
import br.weti.inscricoes.dominio.Participante;
import br.weti.inscricoes.dominio.StatusInscricao;
import br.weti.inscricoes.repositorio.AtividadeRepository;
import br.weti.inscricoes.repositorio.InscricaoRepository;
import br.weti.inscricoes.repositorio.ParticipanteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

/**
 * Regras de negócio de inscrição de participantes em atividades.
 */
@Service
public class InscricaoService {

    private final InscricaoRepository inscricaoRepository;
    private final ParticipanteRepository participanteRepository;
    private final AtividadeRepository atividadeRepository;
    private final ValidadorInscricao validador;
    private final Notificador notificador;

    public InscricaoService(InscricaoRepository inscricaoRepository,
                            ParticipanteRepository participanteRepository,
                            AtividadeRepository atividadeRepository,
                            ValidadorInscricao validador,
                            Notificador notificador) {
        this.inscricaoRepository = inscricaoRepository;
        this.participanteRepository = participanteRepository;
        this.atividadeRepository = atividadeRepository;
        this.validador = validador;
        this.notificador = notificador;
    }

    /**
     * Inscreve um participante em uma atividade. Se a atividade estiver lotada, a inscrição entra
     * na lista de espera (status {@code LISTA_ESPERA}, com {@code posicaoNaFila}).
     *
     * @throws RecursoNaoEncontradoException se o participante ou a atividade não existir
     * @throws RegraNegocioException         se violar alguma regra de {@link ValidadorInscricao}
     */
    @Transactional
    public InscricaoResposta inscrever(Long participanteId, Long atividadeId) {
        Participante participante = participanteRepository.findById(participanteId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Participante " + participanteId + " não encontrado"));
        Atividade atividade = atividadeRepository.findById(atividadeId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Atividade " + atividadeId + " não encontrada"));

        validador.validar(participante, atividade);

        int vagas = vagasRestantes(atividade);
        if (vagas <= 0) {
            return entrarNaListaDeEspera(participante, atividade);
        }

        Inscricao inscricao = inscricaoRepository.save(new Inscricao(participante, atividade, LocalDateTime.now()));
        notificador.inscricaoConfirmada(inscricao);
        return new InscricaoResposta(inscricao.getId(), participante.getNome(), atividade.getTitulo(),
                inscricao.getStatus().name(), atividade.cargaHoraria(), null, vagas - 1);
    }

    /**
     * Cancela uma inscrição. Se ela estava confirmada, a inscrição mais antiga da lista de espera
     * da atividade é confirmada.
     *
     * @throws RecursoNaoEncontradoException se a inscrição não existir
     * @throws RegraNegocioException         se a inscrição já estiver cancelada
     */
    @Transactional
    public void cancelar(Long inscricaoId) {
        Inscricao inscricao = inscricaoRepository.findById(inscricaoId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Inscrição " + inscricaoId + " não encontrada"));
        if (inscricao.getStatus() == StatusInscricao.CANCELADA) {
            throw new RegraNegocioException("Inscrição já cancelada");
        }
        boolean liberouVaga = inscricao.getStatus() == StatusInscricao.CONFIRMADA;
        inscricao.cancelar();
        notificador.inscricaoCancelada(inscricao);

        if (liberouVaga) {
            listaDeEspera(inscricao.getAtividade().getId()).stream().findFirst().ifPresent(proxima -> {
                proxima.confirmar();
                notificador.promovidoDaListaDeEspera(proxima);
            });
        }
    }

    /** Lista de espera da atividade, a inscrição mais antiga primeiro. */
    public List<Inscricao> listaDeEspera(Long atividadeId) {
        return inscricaoRepository.findByAtividadeIdAndStatusOrderByDataHoraAscIdAsc(
                atividadeId, StatusInscricao.LISTA_ESPERA);
    }

    /** Todas as inscrições do participante, inclusive canceladas. */
    public List<Inscricao> listarDoParticipante(Long participanteId) {
        return inscricaoRepository.findByParticipanteId(participanteId);
    }

    /** Vagas da atividade menos inscrições confirmadas. */
    public int vagasRestantes(Atividade atividade) {
        return atividade.getVagas()
                - inscricaoRepository.findByAtividadeIdAndStatus(atividade.getId(), StatusInscricao.CONFIRMADA).size();
    }

    private InscricaoResposta entrarNaListaDeEspera(Participante participante, Atividade atividade) {
        Inscricao inscricao = inscricaoRepository.save(
                new Inscricao(participante, atividade, LocalDateTime.now(), StatusInscricao.LISTA_ESPERA));
        int posicao = listaDeEspera(atividade.getId()).size();
        notificador.entrouNaListaDeEspera(inscricao, posicao);
        return new InscricaoResposta(inscricao.getId(), participante.getNome(), atividade.getTitulo(),
                inscricao.getStatus().name(), null, posicao, 0);
    }
}
