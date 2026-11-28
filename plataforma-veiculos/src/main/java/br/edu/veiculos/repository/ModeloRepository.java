package br.edu.veiculos.repository;

import br.edu.veiculos.model.Modelo;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repositório de persistência para a entidade {@link Modelo}.
 */
@Repository
public interface ModeloRepository extends JpaRepository<Modelo, Long> {

    List<Modelo> findByMarcaId(Long marcaId);

    List<Modelo> findByMarcaIdAndAtivoTrue(Long marcaId);

    List<Modelo> findByAtivoTrue();

    boolean existsByMarcaId(Long marcaId);

    boolean existsByMarcaIdAndNomeIgnoreCase(Long marcaId, String nome);

    Optional<Modelo> findByMarcaIdAndNomeIgnoreCase(Long marcaId, String nome);
}
