package br.weti.inscricoes.dominio;

import java.time.Duration;
import java.time.LocalDateTime;

/**
 * Tipos de atividade e a regra de carga horária de cada um para o certificado.
 */
public enum TipoAtividade {

    MINICURSO {
        @Override
        public double cargaHoraria(LocalDateTime inicio, LocalDateTime fim) {
            return horas(inicio, fim);
        }
    },
    PALESTRA {
        @Override
        public double cargaHoraria(LocalDateTime inicio, LocalDateTime fim) {
            return CARGA_FIXA_PALESTRA;
        }
    },
    OFICINA {
        @Override
        public double cargaHoraria(LocalDateTime inicio, LocalDateTime fim) {
            return horas(inicio, fim) * FATOR_OFICINA;
        }
    };

    /** Palestras contam carga fixa, independentemente da duração. */
    private static final double CARGA_FIXA_PALESTRA = 1.0;
    /** Oficinas contam 50% a mais por exigirem atividade prática. */
    private static final double FATOR_OFICINA = 1.5;

    public abstract double cargaHoraria(LocalDateTime inicio, LocalDateTime fim);

    private static double horas(LocalDateTime inicio, LocalDateTime fim) {
        return Duration.between(inicio, fim).toMinutes() / 60.0;
    }
}
