package com.nimloth.library_books.controller;

import com.nimloth.library_books.dto.LivroRequest;
import com.nimloth.library_books.dto.LivroResponse;
import com.nimloth.library_books.dto.PaginaResponse;
import com.nimloth.library_books.exception.ErroResponse;
import com.nimloth.library_books.model.GeneroPojo;
import com.nimloth.library_books.service.LivroService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.responses.ApiResponses;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.support.ServletUriComponentsBuilder;

import java.net.URI;

@RestController
@RequestMapping("/livros")
@RequiredArgsConstructor
@Tag(name = "Livros", description = "Gerenciamento do acervo de uma biblioteca de livros")
public class LivroController {

    private final LivroService livroService;

    @PostMapping
    @Operation(summary = "Cadastra um novo livro")
    @ApiResponses({
            @ApiResponse(responseCode = "201", description = "Livro criado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados de entrada inválidos",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "409", description = "ISBN já cadastrado",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    public ResponseEntity<LivroResponse> criar(@Valid @RequestBody LivroRequest request) {
        LivroResponse livroCriado = livroService.criar(request);
        URI location = ServletUriComponentsBuilder.fromCurrentRequest()
                .path("/{id}")
                .buildAndExpand(livroCriado.id())
                .toUri();
        return ResponseEntity.created(location).body(livroCriado);
    }

    @GetMapping("/{id}")
    @Operation(summary = "Busca um livro por id", description = "Resultado obtido a partir do cache Redis quando disponível")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Livro encontrado"),
            @ApiResponse(responseCode = "404", description = "Livro não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    public ResponseEntity<LivroResponse> buscarPorId(@PathVariable String id) {
        return ResponseEntity.ok(livroService.buscarPorId(id));
    }

    @GetMapping
    @Operation(summary = "Lista os livros cadastrados de forma paginada")
    @ApiResponse(responseCode = "200", description = "Lista paginada de livros")
    public ResponseEntity<PaginaResponse<LivroResponse>> listar(
            @Parameter(description = "Número da pagina, iniciando em 0") @RequestParam(defaultValue = "0") int pagina,
            @Parameter(description = "Quantidade de itens por página") @RequestParam(defaultValue = "10") int tamanho,
            @Parameter(description = "Filtro opcional por gênero") @RequestParam(required = false) GeneroPojo genero) {
        return ResponseEntity.ok(livroService.listar(pagina, tamanho, genero));
    }

    @PutMapping("/{id}")
    @Operation(summary = "Atualiza um livro existente")
    @ApiResponses({
            @ApiResponse(responseCode = "200", description = "Livro atualizado com sucesso"),
            @ApiResponse(responseCode = "400", description = "Dados de entrada inválidos",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "404", description = "Livro não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class))),
            @ApiResponse(responseCode = "409", description = "ISBN já cadastrado para outro livro",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    public ResponseEntity<LivroResponse> atualizar(@PathVariable String id, @Valid @RequestBody LivroRequest request) {
        return ResponseEntity.ok(livroService.atualizar(id, request));
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Remove um livro", description = "Invalida o cache do livro no Redis apos a exclusão")
    @ApiResponses({
            @ApiResponse(responseCode = "204", description = "Livro removido com sucesso"),
            @ApiResponse(responseCode = "404", description = "Livro não encontrado",
                    content = @Content(schema = @Schema(implementation = ErroResponse.class)))
    })
    public ResponseEntity<Void> deletar(@PathVariable String id) {
        livroService.deletar(id);
        return ResponseEntity.noContent().build();
    }
}
