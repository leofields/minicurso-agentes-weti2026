package br.weti.inscricoes.web;

import br.weti.inscricoes.servico.InscricaoService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class RelatorioControllerTest {

    static final long ABERTURA = 1, AGENTES = 3;
    static final long ANA = 1, BRUNO = 2, CARLA = 3; // Ana e Carla: UFX; Bruno: IFY

    @Autowired
    MockMvc mvc;
    @Autowired
    InscricaoService service;

    @Test
    void listaSoConfirmadasDaInstituicaoSemEmail() throws Exception {
        service.inscrever(ANA, AGENTES);
        service.inscrever(BRUNO, AGENTES);
        service.cancelar(service.inscrever(CARLA, ABERTURA).id());

        mvc.perform(get("/api/relatorios/instituicao").param("nome", "UFX"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].participante").value("Ana Souza"))
                .andExpect(jsonPath("$[0].totalInscritosNaAtividade").value(2))
                .andExpect(jsonPath("$[0].email").doesNotExist());
    }

    @Test
    void parametroNaoEInterpretadoComoQuery() throws Exception {
        service.inscrever(ANA, AGENTES);

        mvc.perform(get("/api/relatorios/instituicao").param("nome", "x' or '1'='1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));
    }
}
