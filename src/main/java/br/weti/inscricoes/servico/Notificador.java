package br.weti.inscricoes.servico;

import br.weti.inscricoes.dominio.Inscricao;

/**
 * Envia avisos aos participantes sobre suas inscrições.
 */
public interface Notificador {

    void inscricaoConfirmada(Inscricao inscricao);

    void entrouNaListaDeEspera(Inscricao inscricao, int posicao);

    void inscricaoCancelada(Inscricao inscricao);

    void promovidoDaListaDeEspera(Inscricao inscricao);
}
