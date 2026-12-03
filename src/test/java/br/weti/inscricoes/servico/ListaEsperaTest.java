package br.weti.inscricoes.servico;

import br.weti.inscricoes.dominio.Inscricao;
import br.weti.inscricoes.dominio.StatusInscricao;
import br.weti.inscricoes.repositorio.InscricaoRepository;
import br.weti.inscricoes.repositorio.ParticipanteRepository;
import br.weti.inscricoes.dominio.Participante;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

/** Especificação da lista de espera (roteiro 03). Oficina de Git (atividade 2) tem 2 vagas. */
@SpringBootTest
@Transactional
class ListaEsperaTest {

    static final long OFICINA_GIT = 2, AGENTES = 3;
    static final long ANA = 1, BRUNO = 2, CARLA = 3;

    @Autowired
    InscricaoService service;
    @Autowired
    InscricaoRepository inscricoes;
    @Autowired
    ParticipanteRepository participantes;

    @Test
    void regra1_atividadeLotadaColocaNaListaDeEsperaComPosicao() {
        lotarOficina();

        Map<String, Object> carla = service.inscrever(CARLA, OFICINA_GIT);
        Map<String, Object> diego = service.inscrever(novoParticipante("diego"), OFICINA_GIT);

        assertThat(carla).containsEntry("status", "LISTA_ESPERA").containsEntry("posicaoNaFila", 1);
        assertThat(diego).containsEntry("status", "LISTA_ESPERA").containsEntry("posicaoNaFila", 2);
    }

    @Test
    void regra2_cancelarConfirmadaPromoveOMaisAntigoDaFila() {
        Long ana = lotarOficina();
        Long carla = id(service.inscrever(CARLA, OFICINA_GIT));
        Long diego = id(service.inscrever(novoParticipante("diego"), OFICINA_GIT));

        service.cancelar(ana);

        assertThat(status(carla)).isEqualTo(StatusInscricao.CONFIRMADA);
        assertThat(status(diego)).isEqualTo(StatusInscricao.LISTA_ESPERA);
        assertThat(service.listaDeEspera(OFICINA_GIT)).extracting(Inscricao::getId).containsExactly(diego);
    }

    @Test
    void regra3_cancelarQuemEstaNaFilaNaoPromoveNinguem() {
        lotarOficina();
        Long carla = id(service.inscrever(CARLA, OFICINA_GIT));
        Long diego = id(service.inscrever(novoParticipante("diego"), OFICINA_GIT));

        service.cancelar(carla);

        assertThat(status(carla)).isEqualTo(StatusInscricao.CANCELADA);
        assertThat(status(diego)).isEqualTo(StatusInscricao.LISTA_ESPERA);
    }

    @Test
    void regra4_listaDeEsperaNaoGeraChoqueDeHorario() {
        lotarOficina();
        service.inscrever(CARLA, OFICINA_GIT); // espera, 09h–12h

        // atividade em outro horário segue normal, e a espera não ocupa o limite de inscrições
        assertThat(service.inscrever(CARLA, AGENTES).get("status")).isEqualTo("CONFIRMADA");
    }

    @Test
    void regra5_naoPodeEntrarDuasVezesNaMesmaAtividade() {
        lotarOficina();
        service.inscrever(CARLA, OFICINA_GIT);

        assertThatThrownBy(() -> service.inscrever(CARLA, OFICINA_GIT))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já inscrito");
    }

    @Test
    void exemploDaEspecificacao() {
        Long ana = lotarOficina();
        Long carla = id(service.inscrever(CARLA, OFICINA_GIT));

        service.cancelar(ana);

        assertThat(status(carla)).isEqualTo(StatusInscricao.CONFIRMADA);
        assertThat(service.listaDeEspera(OFICINA_GIT)).isEmpty();
    }

    private Long lotarOficina() {
        Long ana = id(service.inscrever(ANA, OFICINA_GIT));
        service.inscrever(BRUNO, OFICINA_GIT);
        return ana;
    }

    private long novoParticipante(String nome) {
        return participantes.save(new Participante(nome, nome + "@exemplo.com", "UFX")).getId();
    }

    private StatusInscricao status(Long inscricaoId) {
        return inscricoes.findById(inscricaoId).orElseThrow().getStatus();
    }

    private static Long id(Map<String, Object> resposta) {
        return (Long) resposta.get("id");
    }
}
