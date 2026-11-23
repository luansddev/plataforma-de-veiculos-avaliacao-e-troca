package br.edu.veiculos.controller;

import br.edu.veiculos.app.Aplicacao;
import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.service.UsuarioService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = Aplicacao.class)
@AutoConfigureMockMvc
@Transactional
@SuppressWarnings("null")
class AuthControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private UsuarioService usuarioService;

    private Usuario ana;
    private Usuario gestor;

    @BeforeEach
    void setUp() {
        ana = usuarioService.cadastrar("Ana Souza", "ana@exemplo.com", "senha1234", "11999990000");
        gestor = usuarioService.cadastrar("Carlos Gestor", "gestor@exemplo.com", "senhaGestor123", null);
        usuarioService.alterarPerfil(gestor.getId(), PerfilUsuario.GESTOR);
    }

    private String realizarLoginEObterToken(String email, String senha) throws Exception {
        String loginJson = """
                {
                    "email": "%s",
                    "senha": "%s"
                }
                """.formatted(email, senha);

        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.token").isNotEmpty())
                .andExpect(jsonPath("$.usuario.email").value(email.toLowerCase()))
                .andExpect(jsonPath("$.usuario.senha").doesNotExist())
                .andReturn();

        JsonNode root = objectMapper.readTree(result.getResponse().getContentAsString());
        return root.get("token").asText();
    }

    @Test
    @DisplayName("1. Login com sucesso gera token JWT válido que autentica GET /api/auth/me e PATCH /api/me")
    void loginComSucessoEEdicaoDePerfilComTokenJwt() throws Exception {
        String token = realizarLoginEObterToken("ana@exemplo.com", "senha1234");

        // GET /api/auth/me autenticado apenas pelo cabeçalho Authorization: Bearer <token>
        mockMvc.perform(get("/api/auth/me")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(ana.getId()))
                .andExpect(jsonPath("$.nome").value("Ana Souza"))
                .andExpect(jsonPath("$.email").value("ana@exemplo.com"))
                .andExpect(jsonPath("$.perfil").value("USUARIO"))
                .andExpect(jsonPath("$.senha").doesNotExist());

        // PATCH /api/me para editar nome e telefone
        String patchPerfil = """
                {
                    "nome": "Ana Maria Souza",
                    "telefone": "11977776666"
                }
                """;
        mockMvc.perform(patch("/api/me")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchPerfil))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nome").value("Ana Maria Souza"))
                .andExpect(jsonPath("$.telefone").value("11977776666"));
    }

    @Test
    @DisplayName("2. Login com senha inválida ou e-mail inexistente retorna 401 Unauthorized")
    void loginComSenhaInvalidaRetorna401() throws Exception {
        String senhaErradaJson = """
                {
                    "email": "ana@exemplo.com",
                    "senha": "senhaErrada999"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(senhaErradaJson))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.erro.codigo").value("NAO_AUTENTICADO"));

        String emailInexistenteJson = """
                {
                    "email": "naoexiste@exemplo.com",
                    "senha": "senha1234"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(emailInexistenteJson))
                .andExpect(status().isUnauthorized());
    }

    @Test
    @DisplayName("3. RN04: Login de usuário inativo é recusado com 403 Forbidden (código RN04)")
    void loginDeUsuarioInativoRetorna403Rn04() throws Exception {
        usuarioService.desativar(ana.getId());

        String loginJson = """
                {
                    "email": "ana@exemplo.com",
                    "senha": "senha1234"
                }
                """;

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginJson))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.erro.codigo").value("RN04"));
    }

    @Test
    @DisplayName("4. RNF02 / RN03: Usuário com perfil USUARIO recebe 403 Forbidden ao tentar acessar rotas de GESTOR")
    void usuarioComumRecebe403EmRotaDeGestor() throws Exception {
        String tokenUsuario = realizarLoginEObterToken("ana@exemplo.com", "senha1234");
        String tokenGestor = realizarLoginEObterToken("gestor@exemplo.com", "senhaGestor123");

        // Usuário comum tentando acessar /api/gestor/usuarios -> 403 Forbidden
        mockMvc.perform(get("/api/gestor/usuarios")
                        .header("Authorization", "Bearer " + tokenUsuario))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.erro.codigo").value("RN03"));

        // Usuário comum tentando acessar /api/parametros -> 403 Forbidden
        mockMvc.perform(get("/api/parametros")
                        .header("Authorization", "Bearer " + tokenUsuario))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.erro.codigo").value("RN03"));

        // Usuário comum tentando criar marca -> 403 Forbidden
        mockMvc.perform(post("/api/marcas")
                        .header("Authorization", "Bearer " + tokenUsuario)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"nome\": \"Ford\"}"))
                .andExpect(status().isForbidden());

        // Gestor com token JWT de GESTOR acessa normalmente -> 200 OK
        mockMvc.perform(get("/api/gestor/usuarios")
                        .header("Authorization", "Bearer " + tokenGestor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        // Requisição sem token em rota protegida -> 401 Unauthorized
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.erro.codigo").value("NAO_AUTENTICADO"));
    }

    @Test
    @DisplayName("5. RF03: Troca de senha em PATCH /api/me/senha valida senhaAtual, tamanho mínimo e atualiza o hash BCrypt")
    void trocaDeSenhaValidaSenhaAtualENovaSenha() throws Exception {
        String token = realizarLoginEObterToken("ana@exemplo.com", "senha1234");

        // 1. Senha atual incorreta -> 401 Unauthorized
        mockMvc.perform(patch("/api/me/senha")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senhaAtual\": \"errada123\", \"novaSenha\": \"novaSenhaSegura123\"}"))
                .andExpect(status().isUnauthorized());

        // 2. Nova senha com menos de 8 caracteres -> 400 Bad Request
        mockMvc.perform(patch("/api/me/senha")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senhaAtual\": \"senha1234\", \"novaSenha\": \"curta\"}"))
                .andExpect(status().isBadRequest());

        // 3. Troca válida -> 200 OK
        mockMvc.perform(patch("/api/me/senha")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"senhaAtual\": \"senha1234\", \"novaSenha\": \"novaSenhaSegura123\"}"))
                .andExpect(status().isOk());

        // 4. Senha antiga não funciona mais (401) e nova senha autentica com sucesso (200)
        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"email\": \"ana@exemplo.com\", \"senha\": \"senha1234\"}"))
                .andExpect(status().isUnauthorized());

        realizarLoginEObterToken("ana@exemplo.com", "novaSenhaSegura123");
    }
}
