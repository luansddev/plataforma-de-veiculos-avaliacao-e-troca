package br.edu.veiculos.model;

import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.exception.DadoInvalidoException;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullAndEmptySource;
import org.junit.jupiter.params.provider.ValueSource;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@SuppressWarnings("null")
class UsuarioTest {

    @Test
    @DisplayName("1. Cria um usuário válido: perfil USUARIO, conta ativa e e-mail normalizado")
    void criaUsuarioValido() {
        Usuario usuario = new Usuario("  Ana Souza ", " Ana@Exemplo.COM ", "senha1234");

        assertEquals("Ana Souza", usuario.getNome());
        assertEquals("ana@exemplo.com", usuario.getEmail());
        assertEquals(PerfilUsuario.USUARIO, usuario.getPerfil());
        assertTrue(usuario.isAtivo());
    }

    @ParameterizedTest(name = "2a. Rejeita nome \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejeitaNomeVazio(String nomeInvalido) {
        assertThrows(DadoInvalidoException.class,
                () -> new Usuario(nomeInvalido, "ana@exemplo.com", "senha1234"));
    }

    @ParameterizedTest(name = "2b. Rejeita e-mail \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"   "})
    void rejeitaEmailVazio(String emailInvalido) {
        assertThrows(DadoInvalidoException.class,
                () -> new Usuario("Ana", emailInvalido, "senha1234"));
    }

    @ParameterizedTest(name = "3. Rejeita senha \"{0}\"")
    @NullAndEmptySource
    @ValueSource(strings = {"1234567", "abc"})
    void rejeitaSenhaComMenosDeOitoCaracteres(String senhaInvalida) {
        DadoInvalidoException erro = assertThrows(DadoInvalidoException.class,
                () -> new Usuario("Ana", "ana@exemplo.com", senhaInvalida));
        assertTrue(erro.getMessage().contains("8"));
    }

    @Test
    @DisplayName("Aceita senha com exatamente oito caracteres")
    void aceitaSenhaComOitoCaracteres() {
        Usuario usuario = new Usuario("Ana", "ana@exemplo.com", "12345678");

        assertEquals("12345678", usuario.getSenha());
    }

    @Test
    @DisplayName("Alterações também respeitam as regras e não corrompem o estado")
    void alteracoesRespeitamAsRegras() {
        Usuario usuario = new Usuario("Ana", "ana@exemplo.com", "senha1234");

        assertThrows(DadoInvalidoException.class, () -> usuario.alterarNome(" "));
        assertThrows(DadoInvalidoException.class, () -> usuario.alterarEmail(""));
        assertThrows(DadoInvalidoException.class, () -> usuario.alterarSenha("curta"));

        assertEquals("Ana", usuario.getNome());
        assertEquals("ana@exemplo.com", usuario.getEmail());
        assertEquals("senha1234", usuario.getSenha());

        usuario.alterarNome("Ana Maria");
        assertEquals("Ana Maria", usuario.getNome());
    }

    @Test
    @DisplayName("RN04: desativar mantém os dados e permite reativar")
    void desativaEReativaConta() {
        Usuario usuario = new Usuario("Ana", "ana@exemplo.com", "senha1234");

        usuario.desativar();
        assertFalse(usuario.isAtivo());
        assertEquals("Ana", usuario.getNome());

        usuario.ativar();
        assertTrue(usuario.isAtivo());
    }
}
