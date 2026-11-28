package br.edu.veiculos.repository;

import br.edu.veiculos.model.Peca;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositório de persistência para a entidade {@link Peca}.
 */
@Repository
public interface PecaRepository extends JpaRepository<Peca, Long> {

    List<Peca> findByAtivaTrue();

    List<Peca> findByTipoProblemaId(Long tipoProblemaId);

    List<Peca> findByModeloId(Long modeloId);

    boolean existsByTipoProblemaId(Long tipoProblemaId);

    boolean existsByModeloId(Long modeloId);

    boolean existsByTipoProblemaIdAndNomeIgnoreCaseAndMarcaPecaIgnoreCase(Long tipoProblemaId, String nome, String marcaPeca);
}
