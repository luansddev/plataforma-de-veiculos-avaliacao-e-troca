package br.edu.veiculos.controller;

import br.edu.veiculos.app.Aplicacao;
import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.service.JwtService;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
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
class UsuarioControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JwtService jwtService;

    private String tokenGestor() {
        return "Bearer " + jwtService.gerarToken(null, "gestor@sistema.com", PerfilUsuario.GESTOR);
    }

    @Test
    @DisplayName("POST /api/auth/register cria usuário com status 201, perfil USUARIO e sem expor senha")
    void postRegisterCriaUsuario() throws Exception {
        String payload = """
                {
                    "nome": "Ana Souza",
                    "email": "ana@exemplo.com",
                    "senha": "senha1234",
                    "telefone": "11988887777"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").isNumber())
                .andExpect(jsonPath("$.nome").value("Ana Souza"))
                .andExpect(jsonPath("$.email").value("ana@exemplo.com"))
                .andExpect(jsonPath("$.telefone").value("11988887777"))
                .andExpect(jsonPath("$.perfil").value("USUARIO"))
                .andExpect(jsonPath("$.ativo").value(true))
                .andExpect(jsonPath("$.senha").doesNotExist());
    }

    @Test
    @DisplayName("POST /api/auth/register retorna 409 Conflict quando o e-mail já existe (RN01)")
    void postRegisterEmailDuplicadoRetorna409() throws Exception {
        String payload = """
                {
                    "nome": "Ana Souza",
                    "email": "ana@exemplo.com",
                    "senha": "senha1234"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.erro.codigo").value("RN01"));
    }

    @Test
    @DisplayName("POST /api/auth/register retorna 400 Bad Request para dados inválidos")
    void postRegisterDadosInvalidosRetorna400() throws Exception {
        String payload = """
                {
                    "nome": "Ana",
                    "email": "ana@exemplo.com",
                    "senha": "curta"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.erro.mensagem").exists());
    }

    @Test
    @DisplayName("GET /api/gestor/usuarios lista os usuários cadastrados quando autenticado como GESTOR")
    void getGestorUsuariosListaTodos() throws Exception {
        String payload = """
                {
                    "nome": "Ana Souza",
                    "email": "ana@exemplo.com",
                    "senha": "senha1234"
                }
                """;

        mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(payload))
                .andExpect(status().isCreated());

        mockMvc.perform(get("/api/gestor/usuarios")
                        .header("Authorization", tokenGestor()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].email").value("ana@exemplo.com"));
    }

    @Test
    @DisplayName("PATCH /api/gestor/usuarios/{id} permite ao GESTOR desativar conta (RN04) e alterar perfil (RN02)")
    void patchGestorUsuarioDesativaEMudaPerfil() throws Exception {
        String cadastroJson = """
                {
                    "nome": "Carlos Gestor",
                    "email": "carlos@exemplo.com",
                    "senha": "senha1234"
                }
                """;

        MvcResult result = mockMvc.perform(post("/api/auth/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(cadastroJson))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode criado = objectMapper.readTree(result.getResponse().getContentAsString());
        long id = criado.get("id").asLong();

        String patchJson = """
                {
                    "ativo": false,
                    "perfil": "GESTOR"
                }
                """;

        mockMvc.perform(patch("/api/gestor/usuarios/" + id)
                        .header("Authorization", tokenGestor())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(patchJson))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(id))
                .andExpect(jsonPath("$.ativo").value(false))
                .andExpect(jsonPath("$.perfil").value("GESTOR"));
    }
}
