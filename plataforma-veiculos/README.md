# Plataforma de Veículos com Avaliação e Troca (Back-end)

Projeto acadêmico de Programação Orientada a Objetos e Engenharia de Software em Java.
Este repositório contém o **Back-end** da aplicação, organizado em camadas (`controller`, `service`, `repository`, `model`, `dto`, `enums`, `exception`, `config`).

## Requisitos

- Java 21
- Maven 3.9 ou superior

## Tecnologias

- **Java 21**
- **Spring Boot 3.4** (`Spring Web`, `Spring Data JPA`, `Bean Validation`)
- **Spring Security Crypto** (`BCryptPasswordEncoder` para hash de senhas — RN01 / RNF01)
- **PostgreSQL** (produção / desenvolvimento) e **H2 Database** em modo de compatibilidade PostgreSQL (execução local imediata e testes automatizados)
- **JUnit 5 + MockMvc** (testes unitários e de integração)

## Como executar e testar

```bash
# Compilar e executar toda a suíte de testes (domínio, serviço e controladores REST)
mvn test

# Iniciar a API REST localmente (porta 8080 por padrão)
mvn spring-boot:run
```

## Estrutura de Pacotes

```text
src/main/java/br/edu/veiculos/
├── app/          Aplicacao (entrypoint @SpringBootApplication)
├── config/       SegurancaConfig (BCryptPasswordEncoder)
├── controller/   UsuarioController, CatalogoController, CadastrosBaseController, GaragemController, ManutencaoBaseController, ProblemaVeiculoController, ParametroController, FipeController, AvaliacaoController, PropostaTrocaController, GlobalExceptionHandler
├── dto/          DTOs de requisição, resposta e paginação
├── enums/        PerfilUsuario, StatusVeiculoCatalogo, StatusVeiculoUsuario, GravidadeProblema, StatusProblemaVeiculo, ClasseEstadoAvaliacao, StatusAvaliacao, StatusPropostaTroca
├── exception/    DadoInvalidoException, RegraDeNegocioException, ConflitoException, RecursoNaoEncontradoException, AcessoNegadoException
├── model/        Usuario, Marca, Modelo, VeiculoCatalogo, VeiculoUsuario, TipoProblema, Peca, ProblemaVeiculo, Parametro, CacheFipe, Avaliacao, PropostaTroca, Validacao
├── repository/   UsuarioRepository, MarcaRepository, ModeloRepository, VeiculoCatalogoRepository, VeiculoUsuarioRepository, TipoProblemaRepository, PecaRepository, ProblemaVeiculoRepository, ParametroRepository, CacheFipeRepository, AvaliacaoRepository, PropostaTrocaRepository
└── service/      UsuarioService, CadastrosBaseService, VeiculoCatalogoService, VeiculoUsuarioService, ManutencaoBaseService, ProblemaVeiculoService, ParametroService, FipeService, CalculadoraAvaliacao, AvaliacaoService, PropostaTrocaService
```

## Endpoints REST Implementados

### Usuários e Autenticação
| Método | Rota | Descrição | Regras Aplicadas |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Cadastro público de usuário | `RF01`, `RN01`, `RN02` |
| `GET` | `/api/gestor/usuarios` | Listagem de todos os usuários para o gestor | `RF12` |
| `PATCH` | `/api/gestor/usuarios/{id}` | Inativar/reativar conta (soft delete) e alterar perfil | `RF12`, `RN02`, `RN04` |

### Catálogo de Veículos e Cadastros-Base
| Método | Rota | Descrição | Regras Aplicadas |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/catalogo` e `/api/catalogo/{id}` | Listagem pública paginada e detalhes do veículo | `RF05`, `RF08`, `RN05`, `RNF06` |
| `GET/POST/PATCH/DELETE` | `/api/gestor/catalogo` e `/api/gestor/catalogo/{id}/status` | Gestão completa do catálogo pelo gestor | `RF11`, `RN05`, `RN06`, `RN08` |
| `GET/POST/PATCH/DELETE` | `/api/marcas` e `/api/modelos` | CRUD de marcas e modelos (`DELETE` apenas inativa) | `RF10`, `RN07` |

### Garagem do Usuário, Problemas e Sugestão de Peças
| Método | Rota | Descrição | Regras Aplicadas |
| :--- | :--- | :--- | :--- |
| `GET/POST` | `/api/garagem` | Lista e cadastra veículos na garagem do usuário | `RF18`, `RN03`, `RN09` |
| `GET/PATCH/DELETE` | `/api/garagem/{id}` | Visualiza, atualiza e remove veículo da garagem | `RF18`, `RN03`, `RN09`, `RN14` |
| `GET/POST` | `/api/garagem/{id}/problemas` | Lista e registra problemas no veículo | `RF19`, `RN03`, `RN10`, `RN13` |
| `PATCH/DELETE` | `/api/problemas/{id}` | Resolve (`RESOLVIDO`) ou remove problema do veículo | `RF19`, `RN03` |
| `GET` | `/api/problemas/{id}/pecas-sugeridas` | Top 3 peças compatíveis pelo menor custo por 1.000 km | `RF20`, `RN03`, `RN11`, `RN12` |
| `GET/POST/PATCH/DELETE` | `/api/tipos-problema` e `/api/pecas` | CRUD de tipos de problema e peças (soft delete) | `RF13`, `RN03` |

### Avaliação de Veículos, FIPE e Parâmetros Globais
| Método | Rota | Descrição | Regras Aplicadas |
| :--- | :--- | :--- | :--- |
| `GET/PUT` | `/api/parametros` | Consulta e edição dos 15 parâmetros globais pelo Gestor | `RF15`, `RN20`, `RN24` |
| `GET` | `/api/fipe/consulta` | Consulta o valor FIPE (`?marca=&modelo=&ano=`) via cache | `RF23`, `RN19`, `RNF14` |
| `POST` | `/api/avaliacoes` | Cria avaliação com checklist e retorna detalhamento completo | `RF24`, `RF25`, `RN18` a `RN22`, `RN24` |
| `GET` | `/api/avaliacoes` e `/api/avaliacoes/{id}` | Histórico e detalhamento (Usuário vê as suas, Gestor vê todas) | `RF25`, `RF30`, `RN03`, `RN22` |
| `PATCH` | `/api/avaliacoes/{id}/ajuste` | Ajuste do valor avaliado em até 10% com justificativa (Gestor) | `RN23` |

### Sugestões de Troca e Fluxo de Propostas
| Método | Rota | Descrição | Regras Aplicadas |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/avaliacoes/{id}/sugestoes` | Até 10 veículos `DISPONIVEL` entre 60% e 150% do valor avaliado | `RF26`, `RN03`, `RN25`, `RN26`, `RN30` |
| `POST` | `/api/avaliacoes/{id}/propostas` | Envia proposta de troca (máximo 3 `PENDENTE` por avaliação) | `RF27`, `RN03`, `RN26`, `RN27` |
| `GET` | `/api/propostas` | Lista propostas (Usuário vê as suas, Gestor vê todas) | `RF30`, `RN03`, `RN30` |
| `PATCH` | `/api/propostas/{id}/cancelar` | Cancela proposta pendente pelo usuário dono | `RF27`, `RN03`, `RN28` |
| `PATCH` | `/api/propostas/{id}/aceitar` | Aceita proposta e reserva veículo do catálogo por 72h (Gestor) | `RF28`, `RN28`, `RN29` |
| `PATCH` | `/api/propostas/{id}/recusar` | Recusa proposta pendente (Gestor) | `RF28`, `RN28` |
| `PATCH` | `/api/propostas/{id}/concluir` | Conclui a troca atomicamente (`VENDIDO`, `TROCADO`, cancela demais) | `RF29`, `RN28`, `RN30`, `RN31` |
