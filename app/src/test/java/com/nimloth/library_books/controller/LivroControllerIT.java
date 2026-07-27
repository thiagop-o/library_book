package com.nimloth.library_books.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nimloth.library_books.dto.LivroRequest;
import com.nimloth.library_books.model.GeneroPojo;
import com.nimloth.library_books.repository.LivroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.testcontainers.containers.GenericContainer;
import org.testcontainers.containers.MongoDBContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.utility.DockerImageName;

import static org.hamcrest.Matchers.is;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@Testcontainers
@SpringBootTest
@AutoConfigureMockMvc
class LivroControllerIT {

    @Container
    static final MongoDBContainer MONGO_DB_CONTAINER = new MongoDBContainer(DockerImageName.parse("mongo:7.0"));

    @Container
    static final GenericContainer<?> REDIS_CONTAINER = new GenericContainer<>(DockerImageName.parse("redis:7.2-alpine"))
            .withExposedPorts(6379);

    @DynamicPropertySource
    static void propriedadesDinamicas(DynamicPropertyRegistry registry) {
        registry.add("spring.data.mongodb.uri", MONGO_DB_CONTAINER::getReplicaSetUrl);
        registry.add("spring.data.redis.host", REDIS_CONTAINER::getHost);
        registry.add("spring.data.redis.port", () -> REDIS_CONTAINER.getMappedPort(6379));
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private LivroRepository livroRepository;

    @BeforeEach
    void limparBase() {
        livroRepository.deleteAll();
    }

    private LivroRequest requestValido() {
        return new LivroRequest("Duna", "Frank Herbert", "978-85-7657-853-3", 1965, GeneroPojo.FICCAO_CIENTIFICA, true);
    }

    private String criarLivroERetornarId() throws Exception {
        String resposta = mockMvc.perform(post("/livros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestValido())))
                .andReturn().getResponse().getContentAsString();
        return objectMapper.readTree(resposta).get("id").asText();
    }

    @Test
    @DisplayName("POST /livros deve criar um livro e retornar 201")
    void criar_deveRetornar201() throws Exception {
        mockMvc.perform(post("/livros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestValido())))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.titulo", is("Duna")))
                .andExpect(jsonPath("$.disponivel", is(true)))
                .andExpect(jsonPath("$.id").exists());
    }

    @Test
    @DisplayName("POST /livros deve retornar 400 quando titulo esta em branco")
    void criar_deveRetornar400_quandoTituloEmBranco() throws Exception {
        LivroRequest invalido = new LivroRequest("", "Frank Herbert", "978-85-7657-853-3", 1965, GeneroPojo.FICCAO_CIENTIFICA, true);

        mockMvc.perform(post("/livros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalido)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo", is("DADOS_INVALIDOS")));
    }

    @Test
    @DisplayName("POST /livros deve retornar 400 quando anoPublicacao e futuro")
    void criar_deveRetornar400_quandoAnoPublicacaoFuturo() throws Exception {
        LivroRequest invalido = new LivroRequest("Livro do futuro", "Autor", "978-0-000-00000-1", 9999, GeneroPojo.FICCAO_CIENTIFICA, true);

        mockMvc.perform(post("/livros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(invalido)))
                .andExpect(status().isBadRequest());
    }

    @Test
    @DisplayName("POST /livros deve retornar 400 quando genero nao e um valor valido do enum")
    void criar_deveRetornar400_quandoGeneroInvalido() throws Exception {
        String corpoComGeneroInvalido = """
                {
                  "titulo": "Livro Teste",
                  "autor": "Autor Teste",
                  "isbn": "978-0-000-00000-2",
                  "anoPublicacao": 2020,
                  "genero": "GENERO_INEXISTENTE",
                  "disponivel": true
                }""";

        mockMvc.perform(post("/livros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(corpoComGeneroInvalido))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.codigo", is("REQUISICAO_INVALIDA")));
    }

    @Test
    @DisplayName("POST /livros deve retornar 409 quando isbn ja esta cadastrado")
    void criar_deveRetornar409_quandoIsbnDuplicado() throws Exception {
        criarLivroERetornarId();

        mockMvc.perform(post("/livros")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestValido())))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.codigo", is("ISBN_DUPLICADO")));
    }

    @Test
    @DisplayName("GET /livros/{id} deve retornar 200 com o livro quando ele existe")
    void buscarPorId_deveRetornar200() throws Exception {
        String id = criarLivroERetornarId();

        mockMvc.perform(get("/livros/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(id)))
                .andExpect(jsonPath("$.titulo", is("Duna")));
    }

    @Test
    @DisplayName("GET /livros/{id} deve retornar 404 quando o livro nao existe")
    void buscarPorId_deveRetornar404_quandoNaoExiste() throws Exception {
        mockMvc.perform(get("/livros/{id}", "000000000000000000000000"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.codigo", is("LIVRO_NAO_ENCONTRADO")));
    }

    @Test
    @DisplayName("GET /livros/{id} deve servir do cache Redis em leituras subsequentes")
    void buscarPorId_deveUsarCacheRedis() throws Exception {
        String id = criarLivroERetornarId();

        mockMvc.perform(get("/livros/{id}", id)).andExpect(status().isOk());

        livroRepository.deleteAll();

        mockMvc.perform(get("/livros/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id", is(id)));
    }

    @Test
    @DisplayName("GET /livros deve listar de forma paginada e filtrar por genero")
    void listar_deveRetornarPaginaFiltrada() throws Exception {
        criarLivroERetornarId();
        mockMvc.perform(post("/livros")
                .contentType(MediaType.APPLICATION_JSON)
                .content(objectMapper.writeValueAsString(
                        new LivroRequest("O Hobbit", "J.R.R. Tolkien", "978-0-261-10221-7", 1937, GeneroPojo.FANTASIA, true))));

        mockMvc.perform(get("/livros").param("pagina", "0").param("tamanho", "10"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos", is(2)));

        mockMvc.perform(get("/livros").param("genero", "FANTASIA"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.totalElementos", is(1)))
                .andExpect(jsonPath("$.conteudo[0].titulo", is("O Hobbit")));
    }

    @Test
    @DisplayName("PUT /livros/{id} deve atualizar o livro e invalidar o cache")
    void atualizar_deveAtualizarEInvalidarCache() throws Exception {
        String id = criarLivroERetornarId();
        mockMvc.perform(get("/livros/{id}", id)).andExpect(status().isOk());

        LivroRequest atualizacao = new LivroRequest("Duna - Edicao especial", "Frank Herbert", "978-85-7657-853-3", 1965, GeneroPojo.FICCAO_CIENTIFICA, false);
        mockMvc.perform(put("/livros/{id}", id)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(atualizacao)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo", is("Duna - Edicao especial")))
                .andExpect(jsonPath("$.disponivel", is(false)));

        mockMvc.perform(get("/livros/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.titulo", is("Duna - Edicao especial")));
    }

    @Test
    @DisplayName("PUT /livros/{id} deve retornar 404 quando o livro nao existe")
    void atualizar_deveRetornar404_quandoNaoExiste() throws Exception {
        mockMvc.perform(put("/livros/{id}", "000000000000000000000000")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(requestValido())))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE /livros/{id} deve remover o livro, invalidar o cache e retornar 204")
    void deletar_deveRemoverEInvalidarCache() throws Exception {
        String id = criarLivroERetornarId();
        mockMvc.perform(get("/livros/{id}", id)).andExpect(status().isOk());

        mockMvc.perform(delete("/livros/{id}", id))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/livros/{id}", id))
                .andExpect(status().isNotFound());
    }

    @Test
    @DisplayName("DELETE /livros/{id} deve retornar 404 quando o livro nao existe")
    void deletar_deveRetornar404_quandoNaoExiste() throws Exception {
        mockMvc.perform(delete("/livros/{id}", "000000000000000000000000"))
                .andExpect(status().isNotFound());
    }
}
