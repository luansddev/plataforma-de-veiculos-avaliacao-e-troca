# Plataforma de Veículos com Avaliação e Troca

Projeto acadêmico da disciplina de Programação Orientada a Objetos (Java).
Esta é a **etapa 1**: estrutura do projeto e primeiro conjunto de classes do domínio.
A referência para as próximas etapas é a documentação do projeto (requisitos RF, regras de negócio RN, modelo de dados).

## Requisitos

- Java 21
- Maven 3.9 ou superior

## Como usar

```bash
mvn test        # compila e roda os testes JUnit 5
mvn compile     # só compila
mvn package     # gera o jar em target/

# demonstração simples (imprime alguns objetos e uma regra sendo recusada)
java -cp target/classes br.edu.veiculos.app.Aplicacao
```

Se os acentos aparecerem como `?` no console, rode a demonstração com `java -Dstdout.encoding=UTF-8 ...`.

## Estrutura

```
src/main/java/br/edu/veiculos/
├── model/       entidades do domínio (+ Validacao, usada só dentro do pacote)
├── enums/       PerfilUsuario, StatusVeiculoCatalogo, StatusVeiculoUsuario
├── exception/   DadoInvalidoException
└── app/         Aplicacao (demonstração com saída de console)
src/test/java/br/edu/veiculos/model/   testes JUnit 5
```

## Classes desta etapa

| Classe | Responsabilidade | Regras da documentação |
| --- | --- | --- |
| `Usuario` | Pessoa cadastrada: nome, e-mail, senha, perfil, conta ativa | RN01 (parcial), RN02, RN04 |
| `Marca` | Fabricante: nome e estado de ativação | RN07 (inativar) |
| `Modelo` | Modelo de uma marca: categoria, pressão dos pneus, códigos FIPE | RN07 (inativar), RN17 (dado) |
| `VeiculoCatalogo` | Carro à venda: dados, preço, status, reserva | RN06 |
| `VeiculoUsuario` | Carro da garagem de um usuário | RN09 (parcial), RN14 |

## O que ainda NÃO existe (de propósito)

- Unicidade de e-mail (RN01), placa do catálogo (RN08) e placa por usuário (RN09): dependem de olhar vários objetos, então ficam para a camada de serviço ou repositório.
- Hash de senha e autenticação (RNF01, RNF02), promoção a gestor, transições de status de reserva e de troca (RN29 a RN31).
- Persistência, API, interface gráfica e consulta à FIPE.
