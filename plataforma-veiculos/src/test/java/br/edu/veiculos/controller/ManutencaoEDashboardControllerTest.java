package br.edu.veiculos.controller;

import br.edu.veiculos.app.Aplicacao;
import br.edu.veiculos.enums.PerfilUsuario;
import br.edu.veiculos.model.Usuario;
import br.edu.veiculos.service.JwtService;
import br.edu.veiculos.service.UsuarioService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest(classes = Aplicacao.class)
@AutoConfigureMockMvc
@Transactional
class ManutencaoEDashboardControllerTest {

        @Autowired
        private MockMvc mockMvc;

        @Autowired
        private UsuarioService usuarioService;

        @Autowired
        private JwtService jwtService;

        private String bearerAna;
        private String bearerGestor;

        @BeforeEach
        void setUp() {
                Usuario ana = usuarioService.cadastrar("Ana Souza", "ana@exemplo.com", "senha1234", null);
                Usuario gestor = usuarioService.cadastrar("Carlos Gestor", "gestor@exemplo.com", "senha1234", null);
                gestor = usuarioService.alterarPerfil(gestor.getId(), PerfilUsuario.GESTOR);

                bearerAna = "Bearer " + jwtService.gerarToken(ana);
                bearerGestor = "Bearer " + jwtService.gerarToken(gestor);
        }


        @Test
        @DisplayName("Fluxo REST: /api/gestor/dashboard retorna contadores para o Gestor e 403 para Usuário comum")
        void fluxoCompletoRestDashboard() throws Exception {
                // 1. GET /api/gestor/dashboard (RF16 - restrito ao Gestor)
                mockMvc.perform(get("/api/gestor/dashboard")
                                .header("Authorization", bearerGestor))
                                .andExpect(status().isOk())
                                .andExpect(jsonPath("$.veiculosDisponiveis").isNumber())
                                .andExpect(jsonPath("$.avaliacoesDoMes").isNumber())
                                .andExpect(jsonPath("$.propostasPendentes").isNumber());

                // 2. Usuário comum tentando acessar /api/gestor/dashboard recebe 403 Forbidden
                mockMvc.perform(get("/api/gestor/dashboard")
                                .header("Authorization", bearerAna))
                                .andExpect(status().isForbidden());
        }
}
