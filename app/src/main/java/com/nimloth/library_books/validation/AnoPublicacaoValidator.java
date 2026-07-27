package com.nimloth.library_books.validation;

import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

import java.time.Year;

public class AnoPublicacaoValidator implements ConstraintValidator<AnoPublicacaoValido, Integer> {

    @Override
    public boolean isValid(Integer anoPublicacao, ConstraintValidatorContext context) {
        if (anoPublicacao == null) {
            return false;
        }
        return anoPublicacao > 1000 && anoPublicacao <= Year.now().getValue();
    }
}
