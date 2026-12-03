package br.weti.inscricoes.web;

import br.weti.inscricoes.repositorio.AtividadeRepository;
import br.weti.inscricoes.servico.InscricaoService;
import br.weti.inscricoes.servico.RecursoNaoEncontradoException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDateTime;
import java.util.List;
import java.util.stream.IntStream;

@RestController
@RequestMapping("/api/atividades")
public class AtividadeController {

    private final AtividadeRepository atividadeRepository;
    private final InscricaoService inscricaoService;

    public AtividadeController(AtividadeRepository atividadeRepository, InscricaoService inscricaoService) {
        this.atividadeRepository = atividadeRepository;
        this.inscricaoService = inscricaoService;
    }

    @GetMapping("/{id}/lista-espera")
    public List<PosicaoNaFila> listaDeEspera(@PathVariable Long id) {
        if (!atividadeRepository.existsById(id)) {
            throw new RecursoNaoEncontradoException("Atividade " + id + " não encontrada");
        }
        var fila = inscricaoService.listaDeEspera(id);
        return IntStream.range(0, fila.size())
                .mapToObj(i -> new PosicaoNaFila(i + 1, fila.get(i).getParticipante().getId(),
                        fila.get(i).getParticipante().getNome(), fila.get(i).getDataHora()))
                .toList();
    }

    public record PosicaoNaFila(int posicao, Long participanteId, String nome, LocalDateTime dataHora) {
    }
}
