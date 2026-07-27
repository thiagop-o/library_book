package com.nimloth.library_books.validation;

import jakarta.validation.Constraint;
import jakarta.validation.Payload;

import java.lang.annotation.*;

@Documented
@Constraint(validatedBy = AnoPublicacaoValidator.class)
@Target(ElementType.FIELD)
@Retention(RetentionPolicy.RUNTIME)
public @interface AnoPublicacaoValido {

    String message() default "Ano de publicação deve ser maior que 1000 e menor ou igual ao ano atual";

    Class<?>[] groups() default {};

    Class<? extends Payload>[] payload() default {};
}
