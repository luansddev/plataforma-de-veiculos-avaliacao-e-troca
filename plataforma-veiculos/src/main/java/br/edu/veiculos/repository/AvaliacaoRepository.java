package br.edu.veiculos.repository;

import br.edu.veiculos.model.Avaliacao;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * Repositório de persistência para a entidade {@link Avaliacao}.
 */
@Repository
public interface AvaliacaoRepository extends JpaRepository<Avaliacao, Long> {

    List<Avaliacao> findByVeiculoUsuarioProprietarioIdOrderByIdDesc(Long proprietarioId);

    List<Avaliacao> findByVeiculoUsuarioIdOrderByIdDesc(Long veiculoUsuarioId);
}
