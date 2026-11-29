package br.edu.veiculos.repository;

import br.edu.veiculos.model.ManutencaoRealizada;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

/**
 * Repositório de persistência para a entidade {@link ManutencaoRealizada}.
 */
@Repository
public interface ManutencaoRealizadaRepository extends JpaRepository<ManutencaoRealizada, Long> {

    List<ManutencaoRealizada> findByVeiculoUsuarioIdOrderByDataDescIdDesc(Long veiculoUsuarioId);

    List<ManutencaoRealizada> findByVeiculoUsuarioIdAndPlanoManutencaoIdOrderByDataDescKmDescIdDesc(
            Long veiculoUsuarioId,
            Long planoManutencaoId
    );

    boolean existsByPlanoManutencaoId(Long planoManutencaoId);

    boolean existsByVeiculoUsuarioIdAndPlanoManutencaoIdAndDataAndKm(
            Long veiculoUsuarioId,
            Long planoManutencaoId,
            LocalDate data,
            int km
    );
}
