package br.weti.inscricoes.dominio;

import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;

/** Teste unitário puro: sem Spring e sem banco. */
class TipoAtividadeTest {

    static final LocalDateTime INICIO = LocalDateTime.of(2026, 12, 8, 9, 0);
    static final LocalDateTime FIM = INICIO.plusHours(3);

    @Test
    void minicursoContaADuracao() {
        assertThat(TipoAtividade.MINICURSO.cargaHoraria(INICIO, FIM)).isEqualTo(3.0);
    }

    @Test
    void palestraContaUmaHoraFixa() {
        assertThat(TipoAtividade.PALESTRA.cargaHoraria(INICIO, FIM)).isEqualTo(1.0);
    }

    @Test
    void oficinaContaCinquentaPorCentoAMais() {
        assertThat(TipoAtividade.OFICINA.cargaHoraria(INICIO, FIM)).isEqualTo(4.5);
    }
}
