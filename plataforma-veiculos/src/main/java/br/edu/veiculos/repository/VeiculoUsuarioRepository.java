package br.edu.veiculos.repository;

import br.edu.veiculos.model.VeiculoUsuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repositório de persistência para a entidade {@link VeiculoUsuario}.
 */
@Repository
public interface VeiculoUsuarioRepository extends JpaRepository<VeiculoUsuario, Long> {

    /**
     * Lista todos os veículos pertencentes a um usuário específico (RN03).
     */
    List<VeiculoUsuario> findByProprietarioId(Long proprietarioId);

    /**
     * Busca um veículo específico desde que pertença ao proprietário informado (RN03).
     */
    Optional<VeiculoUsuario> findByIdAndProprietarioId(Long id, Long proprietarioId);

    /**
     * RN09: Verifica se o mesmo usuário já cadastrou um veículo com a placa informada.
     */
    boolean existsByProprietarioIdAndPlaca(Long proprietarioId, String placa);

    /**
     * RN09: Verifica se o mesmo usuário já possui outro veículo (com ID diferente) usando a mesma placa.
     */
    boolean existsByProprietarioIdAndPlacaAndIdNot(Long proprietarioId, String placa, Long id);

    /**
     * RN07: Verifica se existem veículos de usuários vinculados ao modelo.
     */
    boolean existsByModeloId(Long modeloId);

    /**
     * RN07: Verifica se existem veículos de usuários vinculados a qualquer modelo da marca.
     */
    boolean existsByModeloMarcaId(Long marcaId);
}

