package br.weti.inscricoes.web;

import br.weti.inscricoes.dominio.Atividade;
import br.weti.inscricoes.dominio.Inscricao;
import br.weti.inscricoes.dominio.StatusInscricao;
import br.weti.inscricoes.repositorio.InscricaoRepository;
import br.weti.inscricoes.servico.InscricaoService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Relatórios para a organização. Não expõe e-mails: dados de contato não são necessários
 * para o relatório e não há autenticação nesta API.
 */
@RestController
@RequestMapping("/api/relatorios")
public class RelatorioController {

    private final InscricaoRepository inscricaoRepository;
    private final InscricaoService inscricaoService;

    public RelatorioController(InscricaoRepository inscricaoRepository, InscricaoService inscricaoService) {
        this.inscricaoRepository = inscricaoRepository;
        this.inscricaoService = inscricaoService;
    }

    /** Inscrições confirmadas de participantes de uma instituição. */
    @GetMapping("/instituicao")
    public List<LinhaRelatorio> porInstituicao(@RequestParam String nome) {
        List<Inscricao> inscricoes = inscricaoRepository
                .findByParticipanteInstituicaoAndStatusOrderByAtividadeInicio(nome, StatusInscricao.CONFIRMADA);

        Map<Long, Integer> totalPorAtividade = new HashMap<>();
        return inscricoes.stream()
                .map(i -> new LinhaRelatorio(i.getParticipante().getNome(), i.getAtividade().getTitulo(),
                        totalPorAtividade.computeIfAbsent(i.getAtividade().getId(),
                                id -> confirmados(i.getAtividade()))))
                .toList();
    }

    private int confirmados(Atividade atividade) {
        return atividade.getVagas() - inscricaoService.vagasRestantes(atividade);
    }

    public record LinhaRelatorio(String participante, String atividade, int totalInscritosNaAtividade) {
    }
}
