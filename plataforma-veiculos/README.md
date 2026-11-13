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

### Configuração de Banco de Dados

Por padrão, a aplicação sobe com banco em memória H2 em modo de compatibilidade PostgreSQL sem exigir infraestrutura externa. Para conectar a uma instância PostgreSQL real, defina as variáveis de ambiente:

```bash
DB_URL=jdbc:postgresql://localhost:5432/plataforma_veiculos
DB_DRIVER=org.postgresql.Driver
DB_USERNAME=postgres
DB_PASSWORD=sua_senha
```

## Estrutura de Pacotes

```text
src/main/java/br/edu/veiculos/
├── app/          Aplicacao (entrypoint @SpringBootApplication)
├── config/       SegurancaConfig (BCryptPasswordEncoder)
├── controller/   UsuarioController, CatalogoController, CadastrosBaseController, GaragemController, GlobalExceptionHandler
├── dto/          DTOs de requisição, resposta e paginação (PaginaResponse, ErroResponse, etc.)
├── enums/        PerfilUsuario, StatusVeiculoCatalogo, StatusVeiculoUsuario
├── exception/    DadoInvalidoException, ConflitoException, RecursoNaoEncontradoException, AcessoNegadoException
├── model/        Usuario, Marca, Modelo, VeiculoCatalogo, VeiculoUsuario (mapeadas com JPA), Validacao
├── repository/   UsuarioRepository, MarcaRepository, ModeloRepository, VeiculoCatalogoRepository, VeiculoUsuarioRepository
└── service/      UsuarioService, CadastrosBaseService, VeiculoCatalogoService, VeiculoUsuarioService
```

## Endpoints REST Implementados

### Usuários e Autenticação
| Método | Rota | Descrição | Regras Aplicadas |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Cadastro público de usuário | `RF01`, `RN01` (e-mail único + senha com hash BCrypt), `RN02` (perfil `USUARIO`) |
| `GET` | `/api/gestor/usuarios` | Listagem de todos os usuários para o gestor | `RF12` |
| `PATCH` | `/api/gestor/usuarios/{id}` | Inativar/reativar conta (soft delete) e alterar perfil | `RF12`, `RN02` (promoção a `GESTOR`), `RN04` (exclusão lógica) |

### Catálogo de Veículos e Cadastros-Base
| Método | Rota | Descrição | Regras Aplicadas |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/catalogo` | Listagem pública paginada (`?pagina=1&limite=12`) | `RF05`, `RN05` (apenas `DISPONIVEL` e `RESERVADO`), `RNF06` |
| `GET` | `/api/catalogo/{id}` | Detalhes de um veículo do catálogo | `RF08` |
| `GET` | `/api/gestor/catalogo` | Listagem completa do catálogo para o gestor | `RF11` |
| `POST` | `/api/gestor/catalogo` | Cadastro de veículo no catálogo | `RF11`, `RN06` (preço, km, anos), `RN08` (placa única) |
| `PATCH` | `/api/gestor/catalogo/{id}` (ou `/api/gestor/catalogo`) | Atualização parcial de veículo do catálogo | `RF11`, `RN06`, `RN08` |
| `PATCH` | `/api/gestor/catalogo/{id}/status` | Alteração de status (`DISPONIVEL`, `RESERVADO`, `VENDIDO`) | `RF11`, `RN05` |
| `DELETE` | `/api/gestor/catalogo/{id}` (ou `/api/gestor/catalogo?id=`) | Remoção de veículo do catálogo | `RF11` |
| `GET/POST/PATCH/DELETE` | `/api/marcas` e `/api/modelos` | CRUD de marcas e modelos (`DELETE` apenas inativa) | `RF10`, `RN07` (inativação sem exclusão física) |

### Garagem do Usuário (Veículos Privados)
| Método | Rota | Descrição | Regras Aplicadas |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/garagem` | Lista os veículos do usuário autenticado (`X-Usuario-Id` ou `?usuarioId=`) | `RF18`, `RN03` (apenas veículos próprios) |
| `POST` | `/api/garagem` | Cadastra um veículo na garagem do usuário | `RF18`, `RN09` (placa única por usuário) |
| `GET` | `/api/garagem/{id}` | Visualiza os detalhes do veículo da garagem | `RF18`, `RN03` (verifica posse do veículo) |
| `PATCH` | `/api/garagem/{id}` | Atualiza dados do veículo da garagem | `RF18`, `RN03`, `RN09`, `RN14` (odômetro nunca regride) |
| `DELETE` | `/api/garagem/{id}` | Remove um veículo da garagem | `RF18`, `RN03` (verifica posse do veículo) |
