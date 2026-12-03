# Arquitetura — inscricoes-weti

## Camadas

```
web (controllers, DTOs, ErroHandler)
  └─► servico (regras de negócio)
        └─► repositorio (Spring Data JPA)
              └─► dominio (entidades) ─► H2 em memória
```

## Modelo

```mermaid
classDiagram
    class Evento {
        Long id
        String nome
        String local
        LocalDate dataInicio
        LocalDate dataFim
    }
    class Atividade {
        Long id
        String titulo
        TipoAtividade tipo
        LocalDateTime inicio
        LocalDateTime fim
        int vagas
    }
    class Participante {
        Long id
        String nome
        String email
        String instituicao
    }
    class Inscricao {
        Long id
        LocalDateTime dataHora
        StatusInscricao status
        cancelar()
    }
    class TipoAtividade {
        <<enumeration>>
        MINICURSO
        PALESTRA
        OFICINA
    }
    class StatusInscricao {
        <<enumeration>>
        CONFIRMADA
        LISTA_ESPERA
        CANCELADA
    }
    Evento "1" <-- "*" Atividade : evento
    Participante "1" <-- "*" Inscricao : participante
    Atividade "1" <-- "*" Inscricao : atividade
```

## Serviços

- `InscricaoService` — orquestra inscrição, lista de espera e cancelamento.
- `ValidadorInscricao` — duplicidade, limite por participante e choque de horário.
- `Notificador` / `NotificadorConsole` — avisos aos participantes (simulados no console).
- `TipoAtividade.cargaHoraria(...)` — regra de carga horária por tipo.
- `InscricaoResposta` — DTO de resposta do `POST /api/inscricoes`.

## Regras de inscrição
1. Participante e atividade devem existir (404).
2. O participante não pode ter inscrição confirmada ou em espera na mesma atividade (422).
3. Limite de 4 inscrições confirmadas (a lista de espera não conta) por participante (422).
4. Não pode haver choque de horário com outra inscrição confirmada (422).
5. Se a atividade estiver lotada, a inscrição entra na **lista de espera** (`LISTA_ESPERA`,
   com `posicaoNaFila`). Ao cancelar uma inscrição confirmada, a mais antiga da fila é confirmada.
6. Carga horária: minicurso = duração; palestra = 1h; oficina = duração × 1,5.

Dois intervalos `[inicio, fim)` conflitam quando `a.inicio < b.fim && b.inicio < a.fim`
(atividades adjacentes não conflitam). E-mails de participantes são armazenados em minúsculas.

## Endpoints

| Método | Caminho | Sucesso | Erros |
|---|---|---|---|
| GET | `/api/eventos` | 200 | — |
| GET | `/api/eventos/{id}/atividades` | 200 (com `vagasRestantes`) | — |
| POST | `/api/participantes` | 201 | 400 validação, 422 e-mail repetido |
| GET | `/api/participantes/{id}` | 200 | 404 |
| GET | `/api/participantes/{id}/inscricoes` | 200 | 404 |
| POST | `/api/inscricoes` | 201 | 400, 404, 422 |
| DELETE | `/api/inscricoes/{id}` | 204 (promove o 1º da lista de espera) | 404, 422 já cancelada |
| GET | `/api/relatorios/instituicao?nome=` | 200 (inscrições confirmadas, sem e-mail) | 400 |
| GET | `/api/atividades/{id}/lista-espera` | 200 (`posicao`, `participanteId`, `nome`, `dataHora`) | 404 |

Erros seguem o formato *Problem Details* (RFC 9457), com a mensagem em `detail`.
