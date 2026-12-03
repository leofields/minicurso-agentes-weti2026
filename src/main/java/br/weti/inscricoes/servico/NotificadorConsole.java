package br.weti.inscricoes.servico;

import br.weti.inscricoes.dominio.Atividade;
import br.weti.inscricoes.dominio.Inscricao;
import org.springframework.stereotype.Component;

import java.time.format.DateTimeFormatter;

/**
 * Notificador simulado: escreve os e-mails no console.
 */
@Component
public class NotificadorConsole implements Notificador {

    private static final DateTimeFormatter FORMATO = DateTimeFormatter.ofPattern("dd/MM/yyyy 'às' HH:mm");

    @Override
    public void inscricaoConfirmada(Inscricao inscricao) {
        Atividade a = inscricao.getAtividade();
        enviar(inscricao, "Olá, " + inscricao.getParticipante().getNome() + "!\n"
                + "Sua inscrição em \"" + a.getTitulo() + "\" foi confirmada.\n"
                + "Início: " + a.getInicio().format(FORMATO) + "\n"
                + "Carga horária: " + a.cargaHoraria() + "h\n"
                + "Equipe wETI");
    }

    @Override
    public void entrouNaListaDeEspera(Inscricao inscricao, int posicao) {
        enviar(inscricao, "A atividade \"" + inscricao.getAtividade().getTitulo()
                + "\" está lotada. Você está na lista de espera, posição " + posicao + ".");
    }

    @Override
    public void inscricaoCancelada(Inscricao inscricao) {
        enviar(inscricao, "Sua inscrição em \"" + inscricao.getAtividade().getTitulo() + "\" foi cancelada.");
    }

    @Override
    public void promovidoDaListaDeEspera(Inscricao inscricao) {
        enviar(inscricao, "Abriu uma vaga! Sua inscrição em \"" + inscricao.getAtividade().getTitulo()
                + "\" foi confirmada.");
    }

    private void enviar(Inscricao inscricao, String corpo) {
        System.out.println("[EMAIL para " + inscricao.getParticipante().getEmail() + "]\n" + corpo);
    }
}
