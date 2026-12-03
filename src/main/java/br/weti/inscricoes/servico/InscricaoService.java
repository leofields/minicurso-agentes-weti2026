package br.weti.inscricoes.servico;

import br.weti.inscricoes.dominio.Atividade;
import br.weti.inscricoes.dominio.Inscricao;
import br.weti.inscricoes.dominio.Participante;
import br.weti.inscricoes.dominio.StatusInscricao;
import br.weti.inscricoes.dominio.TipoAtividade;
import br.weti.inscricoes.repositorio.AtividadeRepository;
import br.weti.inscricoes.repositorio.InscricaoRepository;
import br.weti.inscricoes.repositorio.ParticipanteRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Duration;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Regras de negócio de inscrição de participantes em atividades.
 */
@Service
public class InscricaoService {

    private final InscricaoRepository inscricaoRepository;
    private final ParticipanteRepository participanteRepository;
    private final AtividadeRepository atividadeRepository;

    public InscricaoService(InscricaoRepository inscricaoRepository,
                            ParticipanteRepository participanteRepository,
                            AtividadeRepository atividadeRepository) {
        this.inscricaoRepository = inscricaoRepository;
        this.participanteRepository = participanteRepository;
        this.atividadeRepository = atividadeRepository;
    }

    /**
     * Inscreve um participante em uma atividade, valida as regras de inscrição, simula o envio de
     * e-mail de confirmação e devolve um resumo da inscrição.
     *
     * @param participanteId id do participante
     * @param atividadeId    id da atividade
     * @return mapa com {@code id}, {@code participante}, {@code atividade}, {@code status},
     *         {@code cargaHoraria} e {@code vagasRestantes}
     * @throws RecursoNaoEncontradoException se o participante ou a atividade não existir
     * @throws RegraNegocioException         se o participante já estiver inscrito (ou na lista de
     *                                       espera), atingir o limite de inscrições ou tiver choque
     *                                       de horário. Se a atividade estiver lotada, a inscrição
     *                                       entra na lista de espera (status {@code LISTA_ESPERA},
     *                                       com {@code posicaoNaFila} na resposta).
     */
    @Transactional
    public Map<String, Object> inscrever(Long participanteId, Long atividadeId) {
        Participante p = participanteRepository.findById(participanteId).orElse(null);
        if (p == null) {
            throw new RecursoNaoEncontradoException("Participante " + participanteId + " não encontrado");
        }
        Atividade a = atividadeRepository.findById(atividadeId).orElse(null);
        if (a == null) {
            throw new RecursoNaoEncontradoException("Atividade " + atividadeId + " não encontrada");
        }

        List<Inscricao> doParticipante =
                inscricaoRepository.findByParticipanteIdAndStatus(p.getId(), StatusInscricao.CONFIRMADA);

        // não pode se inscrever duas vezes na mesma atividade (confirmado ou em lista de espera)
        if (inscricaoRepository.existsByParticipanteIdAndAtividadeIdAndStatusIn(p.getId(), a.getId(),
                List.of(StatusInscricao.CONFIRMADA, StatusInscricao.LISTA_ESPERA))) {
            throw new RegraNegocioException("Participante já inscrito nesta atividade");
        }

        // limite de inscrições por participante
        if (doParticipante.size() >= 4) {
            throw new RegraNegocioException("Limite de inscrições atingido");
        }

        // conflito de horário
        for (Inscricao i : doParticipante) {
            Atividade outra = i.getAtividade();
            if (outra.getInicio().isBefore(a.getFim()) && a.getInicio().isBefore(outra.getFim())) {
                throw new RegraNegocioException("Conflito de horário com a atividade " + outra.getTitulo());
            }
        }

        // vagas: se lotada, entra na lista de espera
        int inscritos = inscricaoRepository.findByAtividadeIdAndStatus(a.getId(), StatusInscricao.CONFIRMADA).size();
        if (inscritos >= a.getVagas()) {
            return entrarNaListaDeEspera(p, a);
        }

        Inscricao inscricao = inscricaoRepository.save(new Inscricao(p, a, LocalDateTime.now()));

        // carga horária para o certificado
        double carga;
        if (a.getTipo() == TipoAtividade.MINICURSO) {
            carga = Duration.between(a.getInicio(), a.getFim()).toMinutes() / 60.0;
        } else if (a.getTipo() == TipoAtividade.PALESTRA) {
            carga = 1;
        } else if (a.getTipo() == TipoAtividade.OFICINA) {
            carga = Duration.between(a.getInicio(), a.getFim()).toMinutes() / 60.0 * 1.5;
        } else {
            carga = 0;
        }

        // notificação por e-mail (simulada)
        DateTimeFormatter f = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");
        String corpo = "Olá, " + p.getNome() + "!\n"
                + "Sua inscrição em \"" + a.getTitulo() + "\" foi confirmada.\n"
                + "Início: " + a.getInicio().format(f) + "\n"
                + "Carga horária: " + carga + "h\n"
                + "Equipe wETI";
        System.out.println("[EMAIL para " + p.getEmail() + "]\n" + corpo);

        Map<String, Object> resposta = new LinkedHashMap<>();
        resposta.put("id", inscricao.getId());
        resposta.put("participante", p.getNome());
        resposta.put("atividade", a.getTitulo());
        resposta.put("status", inscricao.getStatus().name());
        resposta.put("cargaHoraria", carga);
        resposta.put("vagasRestantes", a.getVagas() - inscritos - 1);
        return resposta;
    }

    /**
     * Cancela uma inscrição e simula o envio de e-mail de aviso. Se a inscrição cancelada estava
     * confirmada, a inscrição mais antiga da lista de espera da atividade é confirmada.
     *
     * @param inscricaoId id da inscrição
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
        boolean estavaConfirmada = inscricao.getStatus() == StatusInscricao.CONFIRMADA;
        inscricao.cancelar();
        System.out.println("[EMAIL para " + inscricao.getParticipante().getEmail() + "]\n"
                + "Sua inscrição em \"" + inscricao.getAtividade().getTitulo() + "\" foi cancelada.");

        if (estavaConfirmada) {
            List<Inscricao> fila = listaDeEspera(inscricao.getAtividade().getId());
            if (!fila.isEmpty()) {
                Inscricao promovida = fila.get(0);
                promovida.confirmar();
                System.out.println("[EMAIL para " + promovida.getParticipante().getEmail() + "]\n"
                        + "Abriu uma vaga! Sua inscrição em \"" + promovida.getAtividade().getTitulo()
                        + "\" foi confirmada.");
            }
        }
    }

    /**
     * Lista de espera de uma atividade, em ordem de chegada.
     *
     * @param atividadeId id da atividade
     * @return inscrições com status {@link StatusInscricao#LISTA_ESPERA}, a mais antiga primeiro
     */
    public List<Inscricao> listaDeEspera(Long atividadeId) {
        return inscricaoRepository.findByAtividadeIdAndStatusOrderByDataHoraAscIdAsc(
                atividadeId, StatusInscricao.LISTA_ESPERA);
    }

    private Map<String, Object> entrarNaListaDeEspera(Participante p, Atividade a) {
        Inscricao inscricao = inscricaoRepository.save(
                new Inscricao(p, a, LocalDateTime.now(), StatusInscricao.LISTA_ESPERA));
        int posicao = listaDeEspera(a.getId()).size();
        System.out.println("[EMAIL para " + p.getEmail() + "]\n"
                + "A atividade \"" + a.getTitulo() + "\" está lotada. Você está na lista de espera, posição "
                + posicao + ".");

        Map<String, Object> resposta = new LinkedHashMap<>();
        resposta.put("id", inscricao.getId());
        resposta.put("participante", p.getNome());
        resposta.put("atividade", a.getTitulo());
        resposta.put("status", inscricao.getStatus().name());
        resposta.put("posicaoNaFila", posicao);
        resposta.put("vagasRestantes", 0);
        return resposta;
    }

    /**
     * Lista todas as inscrições do participante, inclusive as canceladas.
     *
     * @param participanteId id do participante
     * @return inscrições do participante (lista vazia se não houver)
     */
    public List<Inscricao> listarDoParticipante(Long participanteId) {
        return inscricaoRepository.findByParticipanteId(participanteId);
    }

    /**
     * Calcula as vagas ainda disponíveis em uma atividade.
     *
     * @param a atividade
     * @return número de vagas menos inscrições confirmadas
     */
    public int vagasRestantes(Atividade a) {
        return a.getVagas() - inscricaoRepository.findByAtividadeIdAndStatus(a.getId(), StatusInscricao.CONFIRMADA).size();
    }
}
