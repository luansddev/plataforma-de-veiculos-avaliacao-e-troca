package br.edu.veiculos.service;

import br.edu.veiculos.app.Aplicacao;
import br.edu.veiculos.dto.AtualizacaoGestorUsuarioRequest;
import br.edu.veiculos.dto.CadastroUsuarioRequest;
import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.exception.ConflitoException;
import br.edu.veiculos.exception.DadoInvalidoException;
import br.edu.veiculos.exception.RecursoNaoEncontradoException;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.repository.UsuarioRepository;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SpringBootTest(classes = Aplicacao.class)
@Transactional
@SuppressWarnings("null")
class UsuarioServiceTest {

    @Autowired
    private UsuarioService usuarioService;

    @Autowired
    private UsuarioRepository usuarioRepository;

    @Autowired
    private PasswordEncoder passwordEncoder;

    @Test
    @DisplayName("RN01 e RN02: Cadastra usuário com perfil USUARIO, conta ativa e senha com hash BCrypt")
    void cadastraUsuarioComSenhaHashEPerfilUsuario() {
        CadastroUsuarioRequest request = new CadastroUsuarioRequest(
                "Ana Souza",
                " Ana.Souza@Exemplo.com ",
                "senhaSegura123",
                "(11) 99999-0000"
        );

        Usuario salvo = usuarioService.cadastrar(request);

        assertNotNull(salvo.getId());
        assertEquals("Ana Souza", salvo.getNome());
        assertEquals("ana.souza@exemplo.com", salvo.getEmail());
        assertEquals("(11) 99999-0000", salvo.getTelefone());
        assertEquals(PerfilUsuario.USUARIO, salvo.getPerfil());
        assertTrue(salvo.isAtivo());
        assertNotNull(salvo.getCriadoEm());

        // RN01: A senha não está em texto puro e corresponde ao hash BCrypt
        assertNotEquals("senhaSegura123", salvo.getSenha());
        assertTrue(salvo.getSenha().startsWith("$2a$") || salvo.getSenha().startsWith("$2b$"));
        assertTrue(passwordEncoder.matches("senhaSegura123", salvo.getSenha()));
    }

    @Test
    @DisplayName("RN01: Rejeita cadastro com e-mail já existente (mesmo com diferença de caixa/espaços)")
    void rejeitaEmailDuplicado() {
        usuarioService.cadastrar("Ana Souza", "ana@exemplo.com", "senha1234", null);

        ConflitoException erro = assertThrows(ConflitoException.class,
                () -> usuarioService.cadastrar("Outra Ana", " ANA@EXEMPLO.COM ", "outraSenha123", null));

        assertEquals("RN01", erro.getCodigoRegra());
        assertEquals(1, usuarioRepository.count());
    }

    @Test
    @DisplayName("RN01: Valida tamanho mínimo da senha antes de aplicar o hash BCrypt")
    void rejeitaSenhaCurtaAntesDoHash() {
        assertThrows(DadoInvalidoException.class,
                () -> usuarioService.cadastrar("Ana Souza", "ana@exemplo.com", "1234567", null));

        assertEquals(0, usuarioRepository.count());
    }

    @Test
    @DisplayName("RN02: Permite que o gestor promova um usuário para o perfil GESTOR")
    void promoveUsuarioParaGestor() {
        Usuario usuario = usuarioService.cadastrar("Carlos Lima", "carlos@exemplo.com", "senha1234", null);
        assertEquals(PerfilUsuario.USUARIO, usuario.getPerfil());

        Usuario promovido = usuarioService.atualizarPeloGestor(
                usuario.getId(),
                new AtualizacaoGestorUsuarioRequest(null, PerfilUsuario.GESTOR)
        );

        assertEquals(PerfilUsuario.GESTOR, promovido.getPerfil());
        assertTrue(promovido.isAtivo());
    }

    @Test
    @DisplayName("RN04: Exclusão lógica (soft delete) apenas inativa o usuário e preserva o registro no banco")
    void realizaExclusaoLogicaSemDeletarDoBanco() {
        Usuario usuario = usuarioService.cadastrar("Bruno Dias", "bruno@exemplo.com", "senha1234", null);
        Long id = usuario.getId();

        Usuario desativado = usuarioService.atualizarPeloGestor(
                id,
                new AtualizacaoGestorUsuarioRequest(false, null)
        );

        assertFalse(desativado.isAtivo());

        // Confirma que o registro continua persistido no banco com todos os dados preservados
        assertTrue(usuarioRepository.existsById(id));
        Usuario noBanco = usuarioService.buscarPorId(id);
        assertFalse(noBanco.isAtivo());
        assertEquals("Bruno Dias", noBanco.getNome());
        assertEquals("bruno@exemplo.com", noBanco.getEmail());

        // Permite reativar posteriormente
        Usuario reativado = usuarioService.ativar(id);
        assertTrue(reativado.isAtivo());
    }

    @Test
    @DisplayName("Lista todos os usuários cadastrados (ativos e inativos) para o gestor")
    void listaTodosOsUsuariosParaGestor() {
        Usuario u1 = usuarioService.cadastrar("Ana", "ana@exemplo.com", "senha1234", null);
        Usuario u2 = usuarioService.cadastrar("Bruno", "bruno@exemplo.com", "senha1234", null);
        usuarioService.desativar(u2.getId());

        List<Usuario> todos = usuarioService.listarTodos();

        assertEquals(2, todos.size());
        assertTrue(todos.stream().anyMatch(u -> u.getId().equals(u1.getId())));
    }

    @Test
    @DisplayName("Lança RecursoNaoEncontradoException ao tentar atualizar usuário inexistente")
    void rejeitaAtualizacaoDeUsuarioInexistente() {
        assertThrows(RecursoNaoEncontradoException.class,
                () -> usuarioService.atualizarPeloGestor(
                        99999L,
                        new AtualizacaoGestorUsuarioRequest(false, PerfilUsuario.GESTOR)
                ));
    }

    @Test
    @DisplayName("Rejeita atualização do gestor quando nenhum campo é informado")
    void rejeitaAtualizacaoVazia() {
        Usuario u = usuarioService.cadastrar("Ana", "ana@exemplo.com", "senha1234", null);

        assertThrows(DadoInvalidoException.class,
                () -> usuarioService.atualizarPeloGestor(u.getId(), new AtualizacaoGestorUsuarioRequest(null, null)));
    }
}

