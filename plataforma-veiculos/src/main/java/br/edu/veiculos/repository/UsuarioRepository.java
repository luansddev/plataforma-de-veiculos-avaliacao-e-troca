package br.edu.veiculos.repository;

import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.model.Usuario;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

/**
 * Repositório de persistência para a entidade {@link Usuario}.
 */
@Repository
public interface UsuarioRepository extends JpaRepository<Usuario, Long> {

    /**
     * Busca um usuário pelo e-mail normalizado (minúsculas).
     */
    Optional<Usuario> findByEmail(String email);

    Optional<Usuario> findByEmailIgnoreCase(String email);

    /**
     * Verifica se já existe usuário com o e-mail informado (RN01).
     */
    boolean existsByEmail(String email);

    /**
     * Lista usuários filtrando pelo estado de ativação da conta (RN04).
     */
    List<Usuario> findByAtivo(boolean ativo);

    /**
     * Lista usuários filtrando pelo perfil de acesso (RN02).
     */
    List<Usuario> findByPerfil(PerfilUsuario perfil);
}

