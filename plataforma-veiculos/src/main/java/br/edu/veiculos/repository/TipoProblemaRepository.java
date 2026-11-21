package br.edu.veiculos.repository;

import br.edu.veiculos.model.TipoProblema;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repositório de persistência para a entidade {@link TipoProblema}.
 */
@Repository
public interface TipoProblemaRepository extends JpaRepository<TipoProblema, Long> {

    boolean existsByNomeIgnoreCase(String nome);

    boolean existsByNomeIgnoreCaseAndIdNot(String nome, Long id);

    Optional<TipoProblema> findByNomeIgnoreCase(String nome);

    List<TipoProblema> findByAtivoTrue();
}
