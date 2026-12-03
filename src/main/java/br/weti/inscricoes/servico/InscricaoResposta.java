package br.weti.inscricoes.servico;

import com.fasterxml.jackson.annotation.JsonInclude;

/**
 * Resumo de uma inscrição recém-criada. {@code cargaHoraria} só aparece em inscrições confirmadas
 * e {@code posicaoNaFila} só em inscrições na lista de espera.
 */
@JsonInclude(JsonInclude.Include.NON_NULL)
public record InscricaoResposta(Long id, String participante, String atividade, String status,
                                Double cargaHoraria, Integer posicaoNaFila, int vagasRestantes) {
}
