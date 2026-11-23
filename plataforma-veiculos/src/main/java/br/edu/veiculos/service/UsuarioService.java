package br.edu.veiculos.service;

import br.edu.veiculos.dto.AtualizacaoGestorUsuarioRequest;
import br.edu.veiculos.dto.CadastroUsuarioRequest;
import br.edu.veiculos.dto.PerfilContaRequest;
import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.exception.ConflitoException;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.exception.NaoAutenticadoException;
import br.edu.veiculos.exception.RecursoNaoEncontradoException;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.repository.UsuarioRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

/**
 * Serviço responsável pelas regras de negócio e casos de uso de {@link Usuario}.
 *
 * <ul>
 *   <li><b>RN01:</b> E-mail único e senha validada (mínimo 8 caracteres) e armazenada com hash BCrypt.</li>
 *   <li><b>RN02:</b> Cadastro público cria sempre o perfil {@link PerfilUsuario#USUARIO}; apenas o gestor altera perfis.</li>
 *   <li><b>RN04:</b> Exclusão lógica (soft delete) — desativa o usuário preservando seus dados no banco.</li>
 *   <li><b>RF03:</b> Edição do próprio perfil (nome e telefone) e troca de senha mediante validação da senha atual.</li>
 * </ul>
 */
@Service
@SuppressWarnings("null")
public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final PasswordEncoder passwordEncoder;

    public UsuarioService(UsuarioRepository usuarioRepository, PasswordEncoder passwordEncoder) {
        this.usuarioRepository = usuarioRepository;
        this.passwordEncoder = passwordEncoder;
    }

    /**
     * Realiza o cadastro público de um novo usuário (RF01, RN01, RN02).
     */
    @Transactional
    public Usuario cadastrar(CadastroUsuarioRequest request) {
        if (request == null) {
            throw new DadoInvalidoException("Os dados de cadastro são obrigatórios.");
        }
        return cadastrar(request.nome(), request.email(), request.senha(), request.telefone());
    }

    /**
     * Sobrecarga para cadastro público recebendo os dados diretamente.
     */
    @Transactional
    public Usuario cadastrar(String nome, String email, String senha, String telefone) {
        // 1. Instancia a entidade validando nome, e-mail, senha bruta (>= 8 caracteres) e definindo perfil USUARIO (RN02)
        Usuario novoUsuario = new Usuario(nome, email, senha, telefone);

        // 2. RN01: Verifica unicidade global do e-mail normalizado
        if (usuarioRepository.existsByEmail(novoUsuario.getEmail())) {
            throw new ConflitoException("RN01", "Já existe um usuário cadastrado com o e-mail informado.");
        }

        // 3. RN01 / RNF01: Armazena a senha com hash BCrypt (nunca em texto puro)
        String senhaHash = passwordEncoder.encode(senha);
        novoUsuario.definirSenhaHash(senhaHash);

        return usuarioRepository.save(novoUsuario);
    }

    /**
     * RF03: Permite ao usuário autenticado editar seu próprio nome e telefone (PATCH /api/me).
     */
    @Transactional
    public Usuario editarProprioPerfil(Long usuarioId, PerfilContaRequest request) {
        if (usuarioId == null) {
            throw new NaoAutenticadoException("Usuário não autenticado.");
        }
        if (request == null || (request.nome() == null && request.telefone() == null)) {
            throw new DadoInvalidoException("Informe ao menos um campo para edição do perfil ('nome' ou 'telefone').");
        }

        Usuario usuario = buscarPorId(usuarioId);

        if (request.nome() != null) {
            usuario.alterarNome(request.nome());
        }
        if (request.telefone() != null) {
            usuario.alterarTelefone(request.telefone());
        }

        return usuarioRepository.save(usuario);
    }

    /**
     * RF03 / RN01 / RNF01: Permite ao usuário autenticado trocar sua senha (PATCH /api/me/senha),
     * exigindo a senha atual correta e validando que a nova senha possua pelo menos 8 caracteres.
     */
    @Transactional
    public Usuario alterarPropriaSenha(Long usuarioId, PerfilContaRequest.AlterarSenha request) {
        if (usuarioId == null) {
            throw new NaoAutenticadoException("Usuário não autenticado.");
        }
        if (request == null || request.senhaAtual() == null || request.senhaAtual().isBlank()) {
            throw new DadoInvalidoException("A senha atual é obrigatória.");
        }
        if (request.novaSenha() == null) {
            throw new DadoInvalidoException("A nova senha é obrigatória.");
        }

        Usuario usuario = buscarPorId(usuarioId);

        if (!passwordEncoder.matches(request.senhaAtual(), usuario.getSenha())) {
            throw new NaoAutenticadoException("A senha atual informada está incorreta.");
        }

        // Valida tamanho mínimo (>= 8 caracteres) na senha bruta antes de gerar o novo hash BCrypt
        usuario.alterarSenha(request.novaSenha());
        usuario.definirSenhaHash(passwordEncoder.encode(request.novaSenha()));

        return usuarioRepository.save(usuario);
    }

    /**
     * Lista todos os usuários cadastrados (ativos e inativos) para visão do gestor (RF12).
     */
    @Transactional(readOnly = true)
    public List<Usuario> listarTodos() {
        return usuarioRepository.findAll();
    }

    /**
     * Busca um usuário pelo ID ou lança {@link RecursoNaoEncontradoException}.
     */
    @Transactional(readOnly = true)
    public Usuario buscarPorId(Long id) {
        if (id == null) {
            throw new DadoInvalidoException("O identificador do usuário é obrigatório.");
        }
        return usuarioRepository.findById(id)
                .orElseThrow(() -> new RecursoNaoEncontradoException(
                        "Usuário com ID " + id + " não encontrado."));
    }

    /**
     * Atualiza o estado de ativação (RN04 - soft delete/reativação) e/ou o perfil (RN02)
     * de um usuário por ação do gestor (RF12).
     */
    @Transactional
    public Usuario atualizarPeloGestor(Long id, AtualizacaoGestorUsuarioRequest request) {
        if (request == null || (request.ativo() == null && request.perfil() == null)) {
            throw new DadoInvalidoException(
                    "Informe ao menos um campo para atualização ('ativo' ou 'perfil').");
        }

        Usuario usuario = buscarPorId(id);

        if (request.perfil() != null) {
            usuario.alterarPerfil(request.perfil());
        }

        if (request.ativo() != null) {
            if (request.ativo()) {
                usuario.ativar();
            } else {
                usuario.desativar();
            }
        }

        return usuarioRepository.save(usuario);
    }

    /**
     * RN04: Realiza a exclusão lógica (soft delete) do usuário, inativando a conta sem removê-la do banco.
     */
    @Transactional
    public Usuario desativar(Long id) {
        Usuario usuario = buscarPorId(id);
        usuario.desativar();
        return usuarioRepository.save(usuario);
    }

    /**
     * Reativa um usuário previamente inativado.
     */
    @Transactional
    public Usuario ativar(Long id) {
        Usuario usuario = buscarPorId(id);
        usuario.ativar();
        return usuarioRepository.save(usuario);
    }

    /**
     * RN02: Altera o perfil de um usuário (ex.: promover a GESTOR).
     */
    @Transactional
    public Usuario alterarPerfil(Long id, PerfilUsuario novoPerfil) {
        Usuario usuario = buscarPorId(id);
        usuario.alterarPerfil(novoPerfil);
        return usuarioRepository.save(usuario);
    }
}
