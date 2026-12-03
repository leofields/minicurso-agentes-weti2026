package br.weti.inscricoes.web;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@Transactional
class InscricaoControllerTest {

    @Autowired
    MockMvc mvc;

    @Test
    void listaAtividadesDoEvento() throws Exception {
        mvc.perform(get("/api/eventos/1/atividades"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(5));
    }

    @Test
    void inscreveParticipanteEmAtividadeComVagas() throws Exception {
        mvc.perform(post("/api/inscricoes")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"participanteId\": 1, \"atividadeId\": 3}"))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.status").value("CONFIRMADA"))
                .andExpect(jsonPath("$.atividade").value("Agentes de Codificação"))
                .andExpect(jsonPath("$.participante").value("Ana Souza"))
                .andExpect(jsonPath("$.cargaHoraria").value(4.0))
                .andExpect(jsonPath("$.vagasRestantes").value(29))
                .andExpect(jsonPath("$.posicaoNaFila").doesNotExist());
    }

    @Test
    void regra6_endpointDaListaDeEsperaEmOrdemDeChegada() throws Exception {
        inscrever(1, 2);
        inscrever(2, 2);
        inscrever(3, 2);

        mvc.perform(get("/api/atividades/2/lista-espera"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].posicao").value(1))
                .andExpect(jsonPath("$[0].participanteId").value(3))
                .andExpect(jsonPath("$[0].nome").value("Carla Dias"));
    }

    @Test
    void listaDeEsperaDeAtividadeInexistente() throws Exception {
        mvc.perform(get("/api/atividades/999/lista-espera")).andExpect(status().isNotFound());
    }

    @Test
    void cancelarRetorna204() throws Exception {
        String corpo = mvc.perform(post("/api/inscricoes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"participanteId\": 1, \"atividadeId\": 1}"))
                .andReturn().getResponse().getContentAsString();
        String id = corpo.replaceAll(".*\"id\":(\\d+).*", "$1");

        mvc.perform(delete("/api/inscricoes/" + id)).andExpect(status().isNoContent());
    }

    private void inscrever(long participante, long atividade) throws Exception {
        mvc.perform(post("/api/inscricoes").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"participanteId\": " + participante + ", \"atividadeId\": " + atividade + "}"))
                .andExpect(status().isCreated());
    }
}
