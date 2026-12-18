package com.rebecmatchapi.rebecmatch_api.repository;

import com.rebecmatchapi.rebecmatch_api.entity.Estudo;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

/**
 * As consultas de listagem só devolvem estudos visíveis: aqueles cujo pesquisador responsável não
 * excluiu a conta (ou que não têm pesquisador associado). Os estudos de um pesquisador excluído
 * continuam no banco, mas saem das buscas.
 */
@Repository
public interface EstudoRepository extends JpaRepository<Estudo, Integer> {

    boolean existsByTrialId(String trialId);

    /**
     * Busca estudos pelo nome científico ou popular das doenças associadas (vocabulário controlado)
     * e, como complemento, pelo texto livre de condição de saúde do próprio estudo. O complemento
     * alcança estudos cujos códigos não constam no vocabulário e estudos cadastrados manualmente.
     */
    @Query(
            "SELECT DISTINCT e FROM Estudo e "
                    + "LEFT JOIN e.doencas d "
                    + "LEFT JOIN e.pesquisador p "
                    + "LEFT JOIN p.usuario u "
                    + "WHERE (LOWER(d.nomeCientifico) LIKE LOWER(CONCAT('%', :termo, '%')) "
                    + "OR LOWER(d.nomePopular) LIKE LOWER(CONCAT('%', :termo, '%')) "
                    + "OR LOWER(e.hcFreetext) LIKE LOWER(CONCAT('%', :termo, '%'))) "
                    + "AND u.excluidoEm IS NULL")
    List<Estudo> findByDoencaNome(@Param("termo") String termo);

    List<Estudo> findByPesquisadorId(Integer pesquisadorId);

    @Query(
            "SELECT e FROM Estudo e "
                    + "LEFT JOIN e.pesquisador p "
                    + "LEFT JOIN p.usuario u "
                    + "WHERE LOWER(e.recruitmentStatus) = LOWER(:status) "
                    + "AND u.excluidoEm IS NULL")
    List<Estudo> findVisiveisByRecruitmentStatus(@Param("status") String status);

    @Query(
            "SELECT e FROM Estudo e "
                    + "LEFT JOIN e.pesquisador p "
                    + "LEFT JOIN p.usuario u "
                    + "WHERE u.excluidoEm IS NULL")
    List<Estudo> findAllVisiveis();
}
