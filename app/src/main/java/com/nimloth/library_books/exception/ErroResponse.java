package com.nimloth.library_books.exception;

import java.time.LocalDateTime;

public record ErroResponse(
        String codigo,
        String mensagem,
        LocalDateTime timestamp) {

    public static ErroResponse de(String codigo, String mensagem) {
        return new ErroResponse(codigo, mensagem, LocalDateTime.now());
    }
}
