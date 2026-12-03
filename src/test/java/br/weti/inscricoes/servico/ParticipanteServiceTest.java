package br.weti.inscricoes.servico;

import br.weti.inscricoes.dominio.Participante;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

@SpringBootTest
@Transactional
class ParticipanteServiceTest {

    @Autowired
    ParticipanteService service;

    // --- Bug #3 (desafio extra): e-mail duplicado com maiúsculas ---

    @Test
    void naoPermiteEmailRepetidoComCaixaDiferente() {
        assertThatThrownBy(() -> service.cadastrar("Ana de Novo", " Ana@Exemplo.com ", "UFX"))
                .isInstanceOf(RegraNegocioException.class);
    }

    @Test
    void armazenaEmailNormalizado() {
        Participante p = service.cadastrar("Diego", "  Diego@Exemplo.COM ", "IFY");

        assertThat(p.getEmail()).isEqualTo("diego@exemplo.com");
    }
}
