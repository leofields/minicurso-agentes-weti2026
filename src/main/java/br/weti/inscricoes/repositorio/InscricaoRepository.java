package br.weti.inscricoes.repositorio;

import br.weti.inscricoes.dominio.Inscricao;
import br.weti.inscricoes.dominio.StatusInscricao;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InscricaoRepository extends JpaRepository<Inscricao, Long> {

    List<Inscricao> findByAtividadeIdAndStatus(Long atividadeId, StatusInscricao status);

    List<Inscricao> findByAtividadeIdAndStatusOrderByDataHoraAscIdAsc(Long atividadeId, StatusInscricao status);

    boolean existsByParticipanteIdAndAtividadeIdAndStatusIn(Long participanteId, Long atividadeId,
                                                           List<StatusInscricao> status);

    List<Inscricao> findByParticipanteIdAndStatus(Long participanteId, StatusInscricao status);

    List<Inscricao> findByParticipanteId(Long participanteId);

    List<Inscricao> findByParticipanteInstituicaoAndStatusOrderByAtividadeInicio(String instituicao,
                                                                              StatusInscricao status);
}
