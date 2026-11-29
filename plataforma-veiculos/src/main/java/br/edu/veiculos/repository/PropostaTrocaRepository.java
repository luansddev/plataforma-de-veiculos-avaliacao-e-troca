package br.edu.veiculos.repository;

import br.edu.veiculos.enums.StatusPropostaTroca;
import br.edu.veiculos.model.PropostaTroca;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositório de persistência para a entidade {@link PropostaTroca}.
 */
@Repository
public interface PropostaTrocaRepository extends JpaRepository<PropostaTroca, Long> {

    List<PropostaTroca> findByAvaliacaoId(Long avaliacaoId);

    List<PropostaTroca> findByAvaliacaoIdAndStatus(Long avaliacaoId, StatusPropostaTroca status);

    long countByAvaliacaoIdAndStatus(Long avaliacaoId, StatusPropostaTroca status);

    List<PropostaTroca> findByVeiculoCatalogoId(Long veiculoCatalogoId);

    List<PropostaTroca> findByVeiculoCatalogoIdAndStatus(Long veiculoCatalogoId, StatusPropostaTroca status);

    boolean existsByVeiculoCatalogoIdAndStatus(Long veiculoCatalogoId, StatusPropostaTroca status);

    List<PropostaTroca> findByStatus(StatusPropostaTroca status);

    List<PropostaTroca> findByAvaliacaoVeiculoUsuarioProprietarioIdOrderByIdDesc(Long proprietarioId);
}
