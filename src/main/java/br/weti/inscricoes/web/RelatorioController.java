package br.weti.inscricoes.web;

import br.weti.inscricoes.dominio.Inscricao;
import jakarta.persistence.EntityManager;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/relatorios")
public class RelatorioController {

    private final EntityManager em;

    public RelatorioController(EntityManager em) {
        this.em = em;
    }

    // relatório para a organização: inscritos de uma instituição
    @GetMapping("/instituicao")
    public List<Map<String, Object>> porInstituicao(@RequestParam String nome) {
        try {
            List<Inscricao> lista = em.createQuery(
                    "select i from Inscricao i where i.participante.instituicao = '" + nome + "'",
                    Inscricao.class).getResultList();

            List<Map<String, Object>> resultado = new ArrayList<>();
            for (Inscricao i : lista) {
                Map<String, Object> linha = new HashMap<>();
                linha.put("participante", i.getParticipante().getNome());
                linha.put("email", i.getParticipante().getEmail());
                linha.put("atividade", i.getAtividade().getTitulo());
                linha.put("totalInscritosNaAtividade", em.createQuery(
                        "select count(x) from Inscricao x where x.atividade.id = " + i.getAtividade().getId())
                        .getSingleResult());
                resultado.add(linha);
            }
            return resultado;
        } catch (Exception e) {
            return new ArrayList<>();
        }
    }
}
