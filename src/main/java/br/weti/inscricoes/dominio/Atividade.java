package br.weti.inscricoes.dominio;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.Entity;
import jakarta.persistence.EnumType;
import jakarta.persistence.Enumerated;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.Id;
import jakarta.persistence.ManyToOne;

import java.time.LocalDateTime;

@Entity
public class Atividade {

    @Id
    @GeneratedValue
    private Long id;

    @JsonIgnore
    @ManyToOne(optional = false)
    private Evento evento;

    private String titulo;

    @Enumerated(EnumType.STRING)
    private TipoAtividade tipo;

    private LocalDateTime inicio;
    private LocalDateTime fim;
    private int vagas;

    protected Atividade() {
    }

    public Atividade(Evento evento, String titulo, TipoAtividade tipo,
                     LocalDateTime inicio, LocalDateTime fim, int vagas) {
        this.evento = evento;
        this.titulo = titulo;
        this.tipo = tipo;
        this.inicio = inicio;
        this.fim = fim;
        this.vagas = vagas;
    }

    public Long getId() { return id; }
    public Evento getEvento() { return evento; }
    public String getTitulo() { return titulo; }
    public TipoAtividade getTipo() { return tipo; }
    public LocalDateTime getInicio() { return inicio; }
    public LocalDateTime getFim() { return fim; }
    public int getVagas() { return vagas; }

    /** Carga horária desta atividade no certificado, conforme o tipo. */
    public double cargaHoraria() {
        return tipo.cargaHoraria(inicio, fim);
    }

    /** Intervalos semiabertos [inicio, fim): atividades adjacentes não conflitam. */
    public boolean conflitaCom(Atividade outra) {
        return inicio.isBefore(outra.fim) && outra.inicio.isBefore(fim);
    }
}
