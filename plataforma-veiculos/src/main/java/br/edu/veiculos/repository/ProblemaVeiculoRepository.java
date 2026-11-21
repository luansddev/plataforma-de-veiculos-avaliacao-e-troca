package br.edu.veiculos.repository;

import br.edu.veiculos.enums.StatusProblemaVeiculo;
import br.edu.veiculos.model.ProblemaVeiculo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositório de persistência para a entidade {@link ProblemaVeiculo}.
 */
@Repository
public interface ProblemaVeiculoRepository extends JpaRepository<ProblemaVeiculo, Long> {

    List<ProblemaVeiculo> findByVeiculoUsuarioId(Long veiculoUsuarioId);

    List<ProblemaVeiculo> findByVeiculoUsuarioIdAndStatus(Long veiculoUsuarioId, StatusProblemaVeiculo status);

    boolean existsByTipoProblemaId(Long tipoProblemaId);
}
