package br.weti.inscricoes.dominio;

import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

import java.time.LocalDateTime;

@Entity
public class Inscricao {

    @Id
    @GeneratedValue
    private Long id;

    @ManyToOne(optional = false)
    private Participante participante;

    @ManyToOne(optional = false)
    private Atividade atividade;

    private LocalDateTime dataHora;

    @Enumerated(EnumType.STRING)
    private StatusInscricao status;

    protected Inscricao() {
    }

    public Inscricao(Participante participante, Atividade atividade, LocalDateTime dataHora) {
        this(participante, atividade, dataHora, StatusInscricao.CONFIRMADA);
    }

    public Inscricao(Participante participante, Atividade atividade, LocalDateTime dataHora,
                     StatusInscricao status) {
        this.participante = participante;
        this.atividade = atividade;
        this.dataHora = dataHora;
        this.status = status;
    }

    public void confirmar() {
        this.status = StatusInscricao.CONFIRMADA;
    }

    public void cancelar() {
        this.status = StatusInscricao.CANCELADA;
    }

    public Long getId() { return id; }
    public Participante getParticipante() { return participante; }
    public Atividade getAtividade() { return atividade; }
    public LocalDateTime getDataHora() { return dataHora; }
    public StatusInscricao getStatus() { return status; }
}
