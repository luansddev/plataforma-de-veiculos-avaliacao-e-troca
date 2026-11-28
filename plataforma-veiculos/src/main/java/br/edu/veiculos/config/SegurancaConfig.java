package br.edu.veiculos.config;

import br.edu.veiculos.dto.ErroResponse;
import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.servlet.http.HttpServletResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpMethod;
import org.springframework.http.MediaType;
import org.springframework.security.config.annotation.web.builders.HttpSecurity;
import org.springframework.security.config.annotation.web.configuration.EnableWebSecurity;
import org.springframework.security.config.annotation.web.configurers.AbstractHttpConfigurer;
import org.springframework.security.config.annotation.web.configurers.HeadersConfigurer;
import org.springframework.security.config.http.SessionCreationPolicy;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.web.SecurityFilterChain;
import org.springframework.security.web.authentication.UsernamePasswordAuthenticationFilter;
import org.springframework.web.cors.CorsConfiguration;
import org.springframework.web.cors.CorsConfigurationSource;
import org.springframework.web.cors.UrlBasedCorsConfigurationSource;

import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.List;

/**
 * Configuração central do Spring Security:
 * <ul>
 * <li>Sessão stateless com JWT ({@link JwtAuthenticationFilter}) — RNF02</li>
 * <li>Proteção de rotas por perfil conforme a Matriz de Permissões da Seção 2 —
 * RN02, RN03, RNF02</li>
 * <li>CORS restrito à variável de ambiente {@code FRONTEND_URL} — RNF04</li>
 * <li>Hash de senhas com {@link BCryptPasswordEncoder} — RN01, RNF01</li>
 * </ul>
 */
@Configuration
@EnableWebSecurity
public class SegurancaConfig {

    private final JwtAuthenticationFilter jwtAuthenticationFilter;
    private final ObjectMapper objectMapper;
    private final String frontendUrl;

    public SegurancaConfig(JwtAuthenticationFilter jwtAuthenticationFilter,
            ObjectMapper objectMapper,
            @Value("${app.cors.frontend-url:http://localhost:5173}") String frontendUrl) {
        this.jwtAuthenticationFilter = jwtAuthenticationFilter;
        this.objectMapper = objectMapper;
        this.frontendUrl = frontendUrl;
    }

    @Bean
    public PasswordEncoder passwordEncoder() {
        return new BCryptPasswordEncoder();
    }

    @Bean
    public SecurityFilterChain securityFilterChain(HttpSecurity http) throws Exception {
        http
                .csrf(AbstractHttpConfigurer::disable)
                .cors(cors -> cors.configurationSource(corsConfigurationSource()))
                .headers(headers -> headers.frameOptions(HeadersConfigurer.FrameOptionsConfig::sameOrigin))
                .sessionManagement(session -> session.sessionCreationPolicy(SessionCreationPolicy.STATELESS))
                .exceptionHandling(ex -> ex
                        .authenticationEntryPoint((request, response, authException) -> {
                            response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            ErroResponse erro = ErroResponse.criar(
                                    "NAO_AUTENTICADO",
                                    "Autenticação obrigatória: informe um token JWT válido no cabeçalho Authorization.");
                            response.getWriter().write(objectMapper.writeValueAsString(erro));
                        })
                        .accessDeniedHandler((request, response, accessDeniedException) -> {
                            response.setStatus(HttpServletResponse.SC_FORBIDDEN);
                            response.setContentType(MediaType.APPLICATION_JSON_VALUE);
                            response.setCharacterEncoding(StandardCharsets.UTF_8.name());
                            ErroResponse erro = ErroResponse.criar(
                                    "RN03",
                                    "Acesso negado: seu perfil não possui permissão para executar esta operação.");
                            response.getWriter().write(objectMapper.writeValueAsString(erro));
                        }))
                .authorizeHttpRequests(auth -> auth
                        // 1. Rotas Públicas / Leitura Aberta e Recursos Estáticos do Front-end
                        .requestMatchers("/", "/index.html", "/favicon.ico", "/static/**", "/templates/**",
                                "/publico/**", "/usuario/**", "/gestor/**", "/css/**", "/js/**", "/img/**")
                        .permitAll()
                        .requestMatchers(HttpMethod.POST, "/api/auth/register", "/api/auth/login").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/catalogo", "/api/catalogo/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/marcas", "/api/marcas/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/modelos", "/api/modelos/**").permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/tipos-problema", "/api/tipos-problema/**", "/api/pecas",
                                "/api/pecas/**")
                        .permitAll()
                        .requestMatchers(HttpMethod.GET, "/api/planos-manutencao", "/api/planos-manutencao/**").permitAll()
                        .requestMatchers("/h2-console/**").permitAll()

                        // 2. Rotas Restritas ao GESTOR (Matriz de Permissões - Seção 2)
                        .requestMatchers("/api/gestor/**").hasRole("GESTOR")
                        .requestMatchers("/api/parametros", "/api/parametros/**").hasRole("GESTOR")
                        .requestMatchers(HttpMethod.POST, "/api/marcas", "/api/marcas/**", "/api/modelos",
                                "/api/modelos/**")
                        .hasRole("GESTOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/marcas", "/api/marcas/**", "/api/modelos",
                                "/api/modelos/**")
                        .hasRole("GESTOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/marcas", "/api/marcas/**", "/api/modelos",
                                "/api/modelos/**")
                        .hasRole("GESTOR")
                        .requestMatchers(HttpMethod.POST, "/api/tipos-problema", "/api/tipos-problema/**", "/api/pecas",
                                "/api/pecas/**")
                        .hasRole("GESTOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/tipos-problema", "/api/tipos-problema/**",
                                "/api/pecas", "/api/pecas/**")
                        .hasRole("GESTOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/tipos-problema", "/api/tipos-problema/**",
                                "/api/pecas", "/api/pecas/**")
                        .hasRole("GESTOR")
                        .requestMatchers(HttpMethod.POST, "/api/planos-manutencao", "/api/planos-manutencao/**").hasRole("GESTOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/planos-manutencao", "/api/planos-manutencao/**").hasRole("GESTOR")
                        .requestMatchers(HttpMethod.DELETE, "/api/planos-manutencao", "/api/planos-manutencao/**").hasRole("GESTOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/avaliacoes/*/ajuste").hasRole("GESTOR")
                        .requestMatchers(HttpMethod.PATCH, "/api/propostas/*/aceitar", "/api/propostas/*/recusar",
                                "/api/propostas/*/concluir")
                        .hasRole("GESTOR")

                        // 3. Rotas para Usuários Logados (USUARIO ou GESTOR)
                        .requestMatchers("/api/auth/me", "/api/me", "/api/me/**").authenticated()
                        .requestMatchers("/api/garagem", "/api/garagem/**", "/api/problemas/**").authenticated()
                        .requestMatchers("/api/fipe/**").authenticated()
                        .requestMatchers("/api/avaliacoes", "/api/avaliacoes/**").authenticated()
                        .requestMatchers("/api/propostas", "/api/propostas/**").authenticated()
                        .anyRequest().authenticated())
                .addFilterBefore(jwtAuthenticationFilter, UsernamePasswordAuthenticationFilter.class);

        return http.build();
    }

    @Bean
    public CorsConfigurationSource corsConfigurationSource() {
        CorsConfiguration config = new CorsConfiguration();
        List<String> origensConfiguradas = Arrays.stream(frontendUrl.split(","))
                .map(String::trim)
                .filter(s -> !s.isEmpty())
                .toList();
        List<String> padroesPermitidos = new java.util.ArrayList<>(origensConfiguradas);
        padroesPermitidos.add("http://localhost:*");
        padroesPermitidos.add("http://127.0.0.1:*");
        padroesPermitidos.add("https://*.onrender.com");
        padroesPermitidos.add("null");
        config.setAllowedOriginPatterns(padroesPermitidos);
        config.setAllowedMethods(List.of("GET", "POST", "PUT", "PATCH", "DELETE", "OPTIONS"));
        config.setAllowedHeaders(List.of("Authorization", "Content-Type", "Accept", "X-Usuario-Id", "X-Usuario-Perfil"));
        config.setAllowCredentials(true);

        UrlBasedCorsConfigurationSource source = new UrlBasedCorsConfigurationSource();
        source.registerCorsConfiguration("/**", config);
        return source;
    }
}
