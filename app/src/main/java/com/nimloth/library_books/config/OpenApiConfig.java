package com.nimloth.library_books.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Contact;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class OpenApiConfig {

    @Bean
    public OpenAPI libraryBooksOpenApi() {
        return new OpenAPI()
                .info(new Info()
                        .title("Biblioteca de Livros API")
                        .description("Microsservico de gerenciamento de uma Biblioteca de Livros")
                        .version("v1")
                        .contact(new Contact().name("Biblioteca de Livros")));
    }
}
