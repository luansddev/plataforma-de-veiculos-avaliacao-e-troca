# Plataforma de Veículos com Avaliação e Troca (Back-end)

Projeto acadêmico de Programação Orientada a Objetos e Engenharia de Software em Java.
Este repositório contém o **Back-end completo (100% dos requisitos de MVP e das 14 tabelas e 31 Regras de Negócio)** da aplicação, organizado em camadas (`controller`, `service`, `repository`, `model`, `dto`, `enums`, `exception`, `config`).

## Requisitos

- Java 21
- Maven 3.9 ou superior

## Tecnologias

- **Java 21**
- **Spring Boot 3.4** (`Spring Web`, `Spring Data JPA`, `Bean Validation`, `Spring Security`)
- **JWT (`jjwt 0.12.6`) + BCrypt** (Autenticação stateless, autorização por perfil `USUARIO` e `GESTOR`, CORS configurável — `RN01` a `RN04`, `RNF01`, `RNF02`, `RNF04`)
- **PostgreSQL** (produção / desenvolvimento) e **H2 Database** em modo de compatibilidade PostgreSQL (execução local imediata e testes automatizados)
- **JUnit 5 + MockMvc + Spring Security Test** (testes unitários e de integração)

## Variáveis de Ambiente

```bash
DB_URL=jdbc:postgresql://localhost:5432/plataforma_veiculos
DB_DRIVER=org.postgresql.Driver
DB_USERNAME=postgres
DB_PASSWORD=sua_senha
JWT_SECRET=seu_segredo_jwt_com_pelo_menos_32_bytes
JWT_EXPIRATION_MS=86400000
FRONTEND_URL=http://localhost:5173
APP_SEED_ENABLED=true
```

## Seed de Dados de Demonstração (`app.seed.enabled`)

A aplicação inclui um `DataSeeder` (`CommandLineRunner`) idempotente controlado pela propriedade `app.seed.enabled` (ou variável de ambiente `APP_SEED_ENABLED`):

- **`app.seed.enabled=true`** (padrão na execução local em `src/main/resources/application.properties`): popula automaticamente o banco caso os registros ainda não existam:
  - **2 usuários de demonstração** (1 `GESTOR` e 1 `USUARIO`);
  - **6 marcas e 12 modelos populares** (com pressões de pneus recomendadas em PSI e valores no `CacheFipe`);
  - **20 veículos variados no catálogo** com status `DISPONIVEL`;
  - **10 tipos de problema e 30 peças** (específicas por modelo e universais);
  - **Planos de manutenção preventiva** para todos os modelos principais.
- **`app.seed.enabled=false`** (configurado em `src/test/resources/application.properties`): desativa o seed automático durante a execução da suíte de testes (`mvn test`).

### Credenciais de Demonstração

| Perfil | E-mail | Senha |
| :--- | :--- | :--- |
| **`GESTOR`** | `gestor@veiculos.com` | `Gestor@123` |
| **`USUARIO`** | `usuario@veiculos.com` | `Usuario@123` |

## Como executar e testar

Você pode utilizar tanto o **Maven Wrapper** (`./mvnw` no Linux/macOS ou `.\mvnw.cmd` no Windows, sem precisar ter o Maven instalado globalmente) quanto o comando `mvn`:

```bash
# Compilar e executar toda a suíte de testes (121 testes automatizados)
./mvnw test          # Linux / macOS
.\mvnw.cmd test      # Windows PowerShell
mvn test             # Maven instalado globalmente

# Iniciar a API REST localmente com o seed de demonstração ativo (porta 8080 por padrão)
./mvnw spring-boot:run
.\mvnw.cmd spring-boot:run

# Iniciar a API REST desativando o seed de demonstração
./mvnw spring-boot:run -Dspring-boot.run.arguments="--app.seed.enabled=false"
```

## Artefatos de Infraestrutura e Apresentação

- **[`Dockerfile`](Dockerfile)**: Build multi-stage com Maven 3.9 + Eclipse Temurin Java 21 (build e runtime JRE enxuto com usuário não-root):
  ```bash
  docker build -t plataforma-veiculos .
  docker run -p 8080:8080 -e SPRING_PROFILES_ACTIVE=default -e APP_SEED_ENABLED=true plataforma-veiculos
  ```
- **[`src/main/resources/application-prod.properties`](src/main/resources/application-prod.properties)**: Perfil de produção (`SPRING_PROFILES_ACTIVE=prod`) configurado para PostgreSQL via `SPRING_DATASOURCE_URL`, `SPRING_DATASOURCE_USERNAME`, `SPRING_DATASOURCE_PASSWORD` e porta dinâmica `PORT`.
- **[`.env.example`](.env.example)**: Modelo completo de variáveis de ambiente para produção sem segredos hardcoded.
- **[`src/main/resources/schema-postgresql.sql`](src/main/resources/schema-postgresql.sql)**: DDL PostgreSQL completo das 14 tabelas relacionais, incluindo `UNIQUE`, `CHECK`, `FOREIGN KEY ... ON DELETE RESTRICT` e índice composto `idx_veiculos_catalogo_status_modelo_preco` em `veiculos_catalogo(status, modelo_id, preco)`.
- **[`curl.example`](curl.example)**: Roteiro completo de comandos `curl` comentados para a apresentação acadêmica (login JWT de Gestor e Usuário, filtros avançados do catálogo, garagem, problemas e Top 3 peças, avaliação + ajuste do gestor, sugestões e conclusão de proposta de troca, e dashboard do gestor).

## Deploy no Render (PostgreSQL + API)

1. **Criar o Banco PostgreSQL no Render**:
   - No painel do Render, clique em **New +** -> **PostgreSQL**.
   - Após a criação, copie os dados da seção **Connections** (`Host`, `Port`, `Database`, `Username` e `Password`).
2. **Criar o Web Service (Docker) no Render**:
   - Clique em **New +** -> **Web Service** e conecte este repositório GitHub.
   - Defina **Root Directory** como `plataforma-veiculos` e **Runtime** como `Docker`.
3. **Configurar as Variáveis de Ambiente (`Environment Variables`)** conforme o [`.env.example`](.env.example):
   - `SPRING_PROFILES_ACTIVE` = `prod`
   - `SPRING_DATASOURCE_URL` = `jdbc:postgresql://<HOST>:5432/<DATABASE>` *(atenção ao prefixo `jdbc:postgresql://`)*
   - `SPRING_DATASOURCE_USERNAME` = `<USERNAME_DO_RENDER>`
   - `SPRING_DATASOURCE_PASSWORD` = `<PASSWORD_DO_RENDER>`
   - `JWT_SECRET` = `<chave_aleatoria_com_32_ou_mais_caracteres>`
   - `FRONTEND_URL` = `https://autovibe-veiculos.onrender.com`
   - `APP_SEED_ENABLED` = `true` (cria automaticamente os usuários de demonstração, os 20 veículos do catálogo, peças e planos de manutenção de forma idempotente na primeira subida).
   - **URL de Produção**: `https://autovibe-veiculos.onrender.com` (API base: `https://autovibe-veiculos.onrender.com/api`)

## Endpoints REST Implementados

### Conta, Autenticação JWT e Gestão de Usuários
| Método | Rota | Acesso | Descrição e Regras |
| :--- | :--- | :--- | :--- |
| `POST` | `/api/auth/register` | Público | Cadastro público de usuário (`RF01`, `RN01`, `RN02`) |
| `POST` | `/api/auth/login` | Público | Login com BCrypt e emissão de token JWT; bloqueia inativos (`RF02`, `RN04`, `RNF02`) |
| `GET` | `/api/auth/me` | Logado | Retorna dados do usuário autenticado sem expor senha (`RF02`) |
| `PATCH` | `/api/me` | Logado | Edita nome e telefone do próprio perfil (`RF03`) |
| `PATCH` | `/api/me/senha` | Logado | Altera a própria senha validando a `senhaAtual` e hash BCrypt (`RF03`, `RN01`) |
| `GET` | `/api/gestor/usuarios` | Gestor | Lista todos os usuários para o gestor (`RF12`) |
| `PATCH` | `/api/gestor/usuarios/{id}` | Gestor | Inativa/reativa conta (soft delete) e altera perfil (`RF12`, `RN02`, `RN04`) |
| `GET` | `/api/gestor/dashboard` | Gestor | Contadores: veículos por status, avaliações do mês e propostas pendentes (`RF16`) |

### Catálogo de Veículos e Cadastros-Base
| Método | Rota | Acesso | Descrição e Regras |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/catalogo` e `/api/catalogo/{id}` | Público | Listagem pública paginada com filtros (`marca`, `modelo`, `precoMin`, `precoMax`, `anoMin`, `anoMax`, `kmMax`, `combustivel`, `cambio`, `categoria`, `q`, `ordem`) e detalhes (`RF05` a `RF08`, `RN05`, `RNF06`) |
| `GET/POST/PATCH/DELETE` | `/api/gestor/catalogo` e `/api/gestor/catalogo/{id}/status` | Gestor | Gestão completa do catálogo pelo gestor (`RF11`, `RN05`, `RN06`, `RN08`) |
| `GET` | `/api/marcas` e `/api/marcas/{id}/modelos` | Público | Consulta de marcas e modelos para filtros e formulários |
| `POST/PATCH/DELETE` | `/api/marcas` e `/api/modelos` | Gestor | CRUD de marcas e modelos (`DELETE` apenas inativa — `RF10`, `RN07`) |

### Garagem do Usuário, Problemas, Peças, Revisões e Calibragem
| Método | Rota | Acesso | Descrição e Regras |
| :--- | :--- | :--- | :--- |
| `GET/POST` | `/api/garagem` | Usuário | Lista e cadastra veículos na garagem do usuário (`RF18`, `RN03`, `RN09`) |
| `GET/PATCH/DELETE` | `/api/garagem/{id}` | Usuário (dono) | Visualiza, atualiza e remove veículo da garagem (`RF18`, `RN03`, `RN09`, `RN14`) |
| `GET/POST` | `/api/garagem/{id}/problemas` | Usuário (dono) | Lista e registra problemas no veículo (`RF19`, `RN03`, `RN10`, `RN13`) |
| `PATCH/DELETE` | `/api/problemas/{id}` | Usuário (dono) | Resolve (`RESOLVIDO`) ou remove problema do veículo (`RF19`, `RN03`) |
| `GET` | `/api/problemas/{id}/pecas-sugeridas` | Usuário (dono) | Top 3 peças compatíveis pelo menor custo por 1.000 km (`RF20`, `RN03`, `RN11`, `RN12`) |
| `GET/POST` | `/api/garagem/{id}/manutencoes` | Usuário (dono) | Status das revisões (`EM_DIA`, `PROXIMA`, `ATRASADA`) e registro de revisão (`RF21`, `RN15`, `RN16`) |
| `PATCH` | `/api/garagem/{id}/calibragem` | Usuário (dono) | Registra data da calibragem e verifica lembrete > 15 dias (`RF22`, `RN17`) |
| `GET` | `/api/tipos-problema`, `/api/pecas`, `/api/planos-manutencao` | Logado / Público | Consulta tipos de problema, peças e planos de manutenção |
| `POST/PATCH/DELETE` | `/api/tipos-problema`, `/api/pecas`, `/api/planos-manutencao` | Gestor | CRUD de tipos de problema, peças e planos de manutenção (`RF13`, `RF14`, `RN03`) |

### Avaliação de Veículos, FIPE e Parâmetros Globais
| Método | Rota | Acesso | Descrição e Regras |
| :--- | :--- | :--- | :--- |
| `GET/PUT` | `/api/parametros` | Gestor | Consulta e edição dos 15 parâmetros globais pelo Gestor (`RF15`, `RN20`, `RN24`) |
| `GET` | `/api/fipe/consulta` | Logado | Consulta o valor FIPE (`?marca=&modelo=&ano=`) via cache (`RF23`, `RN19`, `RNF14`) |
| `POST` | `/api/avaliacoes` | Usuário (dono) | Cria avaliação com checklist e retorna detalhamento completo (`RF24`, `RF25`, `RN18` a `RN22`) |
| `GET` | `/api/avaliacoes` e `/api/avaliacoes/{id}` | Logado | Histórico e detalhamento (Usuário vê as suas, Gestor vê todas — `RN03`, `RN22`) |
| `PATCH` | `/api/avaliacoes/{id}/ajuste` | Gestor | Ajuste do valor avaliado em até 10% com justificativa (`RN23`) |

### Sugestões de Troca e Fluxo de Propostas
| Método | Rota | Acesso | Descrição e Regras |
| :--- | :--- | :--- | :--- |
| `GET` | `/api/avaliacoes/{id}/sugestoes` | Usuário (dono) | Até 10 veículos `DISPONIVEL` entre 60% e 150% do valor avaliado (`RF26`, `RN25`, `RN26`, `RN30`) |
| `POST` | `/api/avaliacoes/{id}/propostas` | Usuário (dono) | Envia proposta de troca (máximo 3 `PENDENTE` por avaliação — `RF27`, `RN27`) |
| `GET` | `/api/propostas` | Logado | Lista propostas (Usuário vê as suas, Gestor vê todas — `RF30`, `RN03`, `RN30`) |
| `PATCH` | `/api/propostas/{id}/cancelar` | Usuário (dono) | Cancela proposta pendente (`RF27`, `RN03`, `RN28`) |
| `PATCH` | `/api/propostas/{id}/aceitar` | Gestor | Aceita proposta e reserva veículo do catálogo por 72h (`RF28`, `RN28`, `RN29`) |
| `PATCH` | `/api/propostas/{id}/recusar` | Gestor | Recusa proposta pendente (`RF28`, `RN28`) |
| `PATCH` | `/api/propostas/{id}/concluir` | Gestor | Conclui a troca atomicamente (`VENDIDO`, `TROCADO`, cancela demais — `RF29`, `RN28`, `RN30`, `RN31`) |
