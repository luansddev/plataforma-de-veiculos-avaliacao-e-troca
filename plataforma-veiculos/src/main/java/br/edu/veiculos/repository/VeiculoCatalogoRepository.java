package br.edu.veiculos.repository;

import br.edu.veiculos.enums.StatusVeiculoCatalogo;
import br.edu.veiculos.model.VeiculoCatalogo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.stereotype.Repository;

import java.util.Collection;
import java.util.List;
import java.util.Optional;

/**
 * Repositório de persistência para a entidade {@link VeiculoCatalogo}.
 */
@Repository
public interface VeiculoCatalogoRepository extends JpaRepository<VeiculoCatalogo, Long>, JpaSpecificationExecutor<VeiculoCatalogo> {

    /**
     * RN08: Verifica se já existe veículo no catálogo com a placa informada.
     */
    boolean existsByPlaca(String placa);

    /**
     * RN08: Verifica se já existe outro veículo (com ID diferente) usando a mesma placa.
     */
    boolean existsByPlacaAndIdNot(String placa, Long id);

    Optional<VeiculoCatalogo> findByPlaca(String placa);

    /**
     * RN07: Verifica se existem veículos do catálogo vinculados ao modelo.
     */
    boolean existsByModeloId(Long modeloId);

    /**
     * RN07: Verifica se existem veículos do catálogo vinculados a qualquer modelo da marca.
     */
    boolean existsByModeloMarcaId(Long marcaId);

    /**
     * RN05: Lista com paginação apenas veículos cujos status estejam na coleção informada
     * (por exemplo, DISPONIVEL e RESERVADO).
     */
    Page<VeiculoCatalogo> findByStatusIn(Collection<StatusVeiculoCatalogo> statuses, Pageable pageable);

    List<VeiculoCatalogo> findByStatusIn(Collection<StatusVeiculoCatalogo> statuses);
}
