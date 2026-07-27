package com.nimloth.library_books.dto;

import com.nimloth.library_books.model.GeneroPojo;
import com.nimloth.library_books.validation.AnoPublicacaoValido;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

public record LivroRequest(
        @NotBlank(message = "titulo é obrigatório") String titulo,
        @NotBlank(message = "autor é obrigatório") String autor,
        @NotBlank(message = "isbn é obrigatório") String isbn,
        @AnoPublicacaoValido Integer anoPublicacao,
        @NotNull(message = "genero é obrigatório") GeneroPojo genero,
        Boolean disponivel) {
}
