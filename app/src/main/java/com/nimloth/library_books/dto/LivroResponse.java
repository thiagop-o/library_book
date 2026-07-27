package com.nimloth.library_books.dto;

import com.nimloth.library_books.model.GeneroPojo;

import java.time.LocalDateTime;

public record LivroResponse(
        String id,
        String titulo,
        String autor,
        String isbn,
        Integer anoPublicacao,
        GeneroPojo genero,
        Boolean disponivel,
        LocalDateTime dataInclusao,
        LocalDateTime dataAtualizacao) {
}
