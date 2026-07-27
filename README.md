# Biblioteca de Livros

Microsserviço de gerenciamento de uma Biblioteca de Livros — CRUD completo com Java 21, Spring Boot 3.5, MongoDB e cache Redis.

## Stack

| Tecnologia | Versão |
|---|---|
| Java | 21 |
| Spring Boot | 3.5.16 (última estável da série 3.x) |
| Spring Data MongoDB | via Spring Boot |
| Spring Data Redis (Spring Cache) | via Spring Boot |
| Maven | 3.9+ |
| Lombok | via Spring Boot |
| ModelMapper | 3.2.6 |
| SpringDoc OpenAPI | 2.8.17 |
| JUnit 5 / Mockito | via Spring Boot |
| Testcontainers | via Spring Boot (MongoDB + Redis reais nos testes de integração) |

## Arquitetura

Clean Architecture simplificada, camadas em sentido único:

```
Controller → Service → Repository → MongoDB
                 ↕
             Redis (Cache)
```

- **Controller** (`controller/LivroController`): apenas orquestra a requisição HTTP (bind, validação via `@Valid`, status code). Nenhuma regra de negócio.
- **Service** (`service/LivroService`): toda a regra de negócio — unicidade de ISBN, "livro não encontrado", cache. É uma classe concreta, não uma interface `LivroService`/`LivroServiceImpl`: só existe (e não há indício de que vá existir) uma única implementação, então a interface extra seria cerimônia sem ganho de testabilidade (Mockito mocka classes concretas normalmente).
- **Repository** (`repository/LivroRepository`): só acesso a dados via Spring Data MongoDB.
- **DTOs** (`dto/*`): `record`s do Java 21 — `LivroRequest`, `LivroResponse`, `PaginaResponse<T>`.
- **Entidade** (`model/Livro`): `@Document` do Spring Data MongoDB.

### ModelMapper e records

`LivroRequest`/`LivroResponse` são `record`s imutáveis. A resolução automática de propriedades do ModelMapper foi desenhada para JavaBeans (`getX`/`setX`) e fica ambígua com accessors de record — por isso os dois mapeamentos (`Livro → LivroResponse` e `LivroRequest → Livro`) são registrados como `Converter` explícitos via `createTypeMap(...).setConverter(...)` em `config/ModelMapperConfig`. Isso também evita uma pegadinha real do ModelMapper: `addConverter(Converter<S,D>)` usa reflection sobre a interface implementada para descobrir `S`/`D`, o que **não funciona com lambdas** (classe sintética sem essa informação) — por isso os tipos são informados explicitamente na criação do `TypeMap`, em vez de depender de inferência.

### Cache Redis

- Provider: Spring Cache com Redis (`spring.cache.type=redis`).
- Chave: `biblioteca:livro:{id}` — configurado em `config/CacheConfig` computando o prefixo do cache como `"biblioteca:" + cacheName + ":"` com `cacheName = "livro"`.
- TTL: 10 minutos (`entryTtl`), com serialização JSON (`GenericJackson2JsonRedisSerializer` + `JavaTimeModule` para `LocalDateTime`).
- `GET /livros/{id}` usa `@Cacheable`.
- `PUT` e `DELETE /livros/{id}` usam `@CacheEvict` para invalidar o cache — o dado crítico nunca vive só no cache, a fonte de verdade é sempre o MongoDB.

### Validação e erros

- Validação de formato/obrigatoriedade no DTO via `jakarta.validation` (`@NotBlank`, `@NotNull`) e uma constraint customizada `@AnoPublicacaoValido` (ano > 1000 e ≤ ano atual).
- Validação de enum (`genero`) é resolvida pela própria desserialização Jackson: um valor fora de `GeneroPojo` já falha no parse do JSON e cai no handler de erro abaixo.
- Regras que dependem do banco (unicidade de ISBN, existência do livro) ficam no `Service`, lançando `NegocioException` (código + mensagem + `HttpStatus`).
- `exception/GlobalExceptionHandler` (`@RestControllerAdvice`) centraliza a tradução de exceções para o formato padronizado:

```json
{
  "codigo": "LIVRO_NAO_ENCONTRADO",
  "mensagem": "Livro com id '123' não encontrado.",
  "timestamp": "2025-04-27T14:30:00"
}
```

| Código | Situação | HTTP |
|---|---|---|
| `DADOS_INVALIDOS` | Falha de `@Valid` no DTO | 400 |
| `REQUISICAO_INVALIDA` | JSON malformado / enum inválido | 400 |
| `LIVRO_NAO_ENCONTRADO` | Id inexistente | 404 |
| `ISBN_DUPLICADO` | ISBN já cadastrado (em outro livro, no caso de update) | 409 |
| `ERRO_INTERNO` | Qualquer outra falha não mapeada | 500 |

## Endpoints

Documentação interativa: `http://localhost:8080/swagger-ui.html`.

| Método | Rota | Descrição |
|---|---|---|
| `POST` | `/livros` | Cria um livro — `201` |
| `GET` | `/livros/{id}` | Busca por id (cache Redis, TTL 10 min) — `200` / `404` |
| `GET` | `/livros?pagina=&tamanho=&genero=` | Lista paginada, `genero` opcional — `200` |
| `PUT` | `/livros/{id}` | Atualiza (invalida cache) — `200` / `404` / `409` |
| `DELETE` | `/livros/{id}` | Remove (invalida cache) — `204` / `404` |

## Como rodar

Pré-requisitos: Java 21, Docker (para MongoDB/Redis locais e para os testes de integração com Testcontainers).

```bash
cd app
docker compose up -d
./mvnw spring-boot:run
```

A aplicação sobe em `http://localhost:8080`. Variáveis de ambiente disponíveis: `MONGODB_URI`, `REDIS_HOST`, `REDIS_PORT`, `SERVER_PORT` (veja `application.yml`).

## Testes

```bash
./mvnw clean verify
```

- **Unidade** (`service/LivroServiceTest`): regras da camada `Service` com Mockito mockando `LivroRepository` — caminho feliz e erros (ISBN duplicado, livro não encontrado) para cada operação.
- **Integração** (`controller/LivroControllerIT`): sobe MongoDB e Redis reais via Testcontainers, testa os endpoints `POST/GET/PUT/DELETE` fim a fim pelo `MockMvc`, incluindo `400`/`404`/`409` e o comportamento do cache (leitura servida pelo Redis, invalidação em `PUT`/`DELETE`). Requer Docker rodando.
- **Cobertura**: JaCoCo configurado com `check` de mínimo 80% de linhas no `verify` (excluindo classes de configuração, DTOs e a entidade, que não carregam lógica própria). Relatório HTML em `target/site/jacoco/index.html`.
