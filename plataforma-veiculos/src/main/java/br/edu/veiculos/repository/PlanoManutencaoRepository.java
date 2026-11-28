package br.edu.veiculos.repository;

import br.edu.veiculos.model.PlanoManutencao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositório de persistência para a entidade {@link PlanoManutencao}.
 */
@Repository
public interface PlanoManutencaoRepository extends JpaRepository<PlanoManutencao, Long> {

    List<PlanoManutencao> findByModeloId(Long modeloId);

    boolean existsByModeloId(Long modeloId);

    boolean existsByModeloIdAndItemIgnoreCase(Long modeloId, String item);
}
