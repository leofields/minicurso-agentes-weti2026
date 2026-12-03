package br.weti.inscricoes.servico;

import br.weti.inscricoes.dominio.Atividade;
import br.weti.inscricoes.dominio.Evento;
import br.weti.inscricoes.dominio.TipoAtividade;
import br.weti.inscricoes.repositorio.AtividadeRepository;
import br.weti.inscricoes.repositorio.EventoRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.Map;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class InscricaoServiceTest {

    // IDs dos dados de exemplo (DadosIniciais)
    static final long ABERTURA = 1, OFICINA_GIT = 2, AGENTES = 3, SEGURANCA_APIS = 4, KOTLIN = 5;
    static final long ANA = 1, BRUNO = 2, CARLA = 3;

    @Autowired
    InscricaoService service;
    @Autowired
    ParticipanteService participanteService;
    @Autowired
    AtividadeRepository atividades;
    @Autowired
    EventoRepository eventos;

    // --- Bug #1: overbooking ---

    @Test
    void naoConfirmaInscricaoAlemDoNumeroDeVagas() {
        service.inscrever(ANA, OFICINA_GIT);
        service.inscrever(BRUNO, OFICINA_GIT);

        // a partir do roteiro 03, a inscrição excedente vai para a lista de espera
        assertThat(service.inscrever(CARLA, OFICINA_GIT).get("status")).isEqualTo("LISTA_ESPERA");
        assertThat(service.vagasRestantes(atividades.findById(OFICINA_GIT).orElseThrow())).isZero();
    }

    @Test
    void ultimaVagaPodeSerOcupada() {
        service.inscrever(ANA, OFICINA_GIT);

        Map<String, Object> resposta = service.inscrever(BRUNO, OFICINA_GIT);

        assertThat(resposta.get("vagasRestantes")).isEqualTo(0);
    }

    // --- Bug #2: choque de horário ---

    @Test
    void detectaChoqueQuandoNovaAtividadeEstaDentroDeOutraJaInscrita() {
        service.inscrever(BRUNO, AGENTES);

        assertThatThrownBy(() -> service.inscrever(BRUNO, SEGURANCA_APIS))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Conflito de horário");
    }

    /** Atividade já inscrita: 10h–12h. */
    @ParameterizedTest(name = "{0}: {1}–{2} conflita? {3}")
    @CsvSource({
            "sobreposição no início, 11:00, 13:00, true",
            "sobreposição no fim,    09:00, 11:00, true",
            "contida,                10:30, 11:30, true",
            "contém,                 09:00, 13:00, true",
            "idêntica,               10:00, 12:00, true",
            "adjacente depois,       12:00, 13:00, false",
            "adjacente antes,        09:00, 10:00, false",
            "disjunta,               14:00, 15:00, false",
    })
    void choqueDeHorario(String caso, LocalTime inicio, LocalTime fim, boolean conflita) {
        long existente = novaAtividade(LocalTime.of(10, 0), LocalTime.of(12, 0));
        long nova = novaAtividade(inicio, fim);
        service.inscrever(ANA, existente);

        if (conflita) {
            assertThatThrownBy(() -> service.inscrever(ANA, nova))
                    .isInstanceOf(RegraNegocioException.class)
                    .hasMessageContaining("Conflito de horário");
        } else {
            assertThatCode(() -> service.inscrever(ANA, nova)).doesNotThrowAnyException();
        }
    }

    @Test
    void atividadeCanceladaNaoGeraChoque() {
        long existente = novaAtividade(LocalTime.of(10, 0), LocalTime.of(12, 0));
        long nova = novaAtividade(LocalTime.of(10, 0), LocalTime.of(12, 0));
        Long inscricao = (Long) service.inscrever(ANA, existente).get("id");
        service.cancelar(inscricao);

        assertThatCode(() -> service.inscrever(ANA, nova)).doesNotThrowAnyException();
    }

    // --- Regressão: regras que já funcionavam ---

    @Test
    void naoPermiteInscricaoDuplicada() {
        service.inscrever(ANA, ABERTURA);

        assertThatThrownBy(() -> service.inscrever(ANA, ABERTURA))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já inscrito");
    }

    @Test
    void limiteDeQuatroInscricoesPorParticipante() {
        service.inscrever(ANA, ABERTURA);
        service.inscrever(ANA, OFICINA_GIT);
        service.inscrever(ANA, AGENTES);
        service.inscrever(ANA, KOTLIN);
        long quinta = novaAtividade(LocalTime.of(18, 0), LocalTime.of(19, 0));

        assertThatThrownBy(() -> service.inscrever(ANA, quinta))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("Limite");
    }

    @Test
    void participanteOuAtividadeInexistente() {
        assertThatThrownBy(() -> service.inscrever(999L, ABERTURA))
                .isInstanceOf(RecursoNaoEncontradoException.class);
        assertThatThrownBy(() -> service.inscrever(ANA, 999L))
                .isInstanceOf(RecursoNaoEncontradoException.class);
    }

    @Test
    void naoCancelaInscricaoJaCancelada() {
        Long inscricao = (Long) service.inscrever(ANA, ABERTURA).get("id");
        service.cancelar(inscricao);

        assertThatThrownBy(() -> service.cancelar(inscricao))
                .isInstanceOf(RegraNegocioException.class)
                .hasMessageContaining("já cancelada");
    }

    @Test
    void cancelamentoLiberaVaga() {
        Long inscricao = (Long) service.inscrever(ANA, OFICINA_GIT).get("id");
        service.inscrever(BRUNO, OFICINA_GIT);
        service.cancelar(inscricao);

        assertThat(service.inscrever(CARLA, OFICINA_GIT).get("status")).isEqualTo("CONFIRMADA");
    }

    @Test
    void cargaHorariaPorTipo() {
        assertThat(service.inscrever(ANA, AGENTES).get("cargaHoraria")).isEqualTo(4.0);
        assertThat(service.inscrever(ANA, ABERTURA).get("cargaHoraria")).isEqualTo(1.0);
        assertThat(service.inscrever(ANA, OFICINA_GIT).get("cargaHoraria")).isEqualTo(4.5);
    }

    private long novaAtividade(LocalTime inicio, LocalTime fim) {
        Evento evento = eventos.findById(1L).orElseThrow();
        LocalDateTime dia = LocalDateTime.of(2026, 12, 10, 0, 0);
        return atividades.save(new Atividade(evento, "Atividade de teste", TipoAtividade.PALESTRA,
                dia.with(inicio), dia.with(fim), 10)).getId();
    }
}
