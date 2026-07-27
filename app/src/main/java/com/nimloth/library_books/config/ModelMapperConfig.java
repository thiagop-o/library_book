package com.nimloth.library_books.config;

import com.nimloth.library_books.dto.LivroRequest;
import com.nimloth.library_books.dto.LivroResponse;
import com.nimloth.library_books.model.Livro;
import org.modelmapper.Converter;
import org.modelmapper.ModelMapper;
import org.modelmapper.convention.MatchingStrategies;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class ModelMapperConfig {

    @Bean
    public ModelMapper modelMapper() {
        ModelMapper modelMapper = new ModelMapper();
        modelMapper.getConfiguration().setMatchingStrategy(MatchingStrategies.STRICT);
        modelMapper.createTypeMap(Livro.class, LivroResponse.class).setConverter(livroParaLivroResponse());
        modelMapper.createTypeMap(LivroRequest.class, Livro.class).setConverter(livroRequestParaLivro());
        return modelMapper;
    }

    private Converter<Livro, LivroResponse> livroParaLivroResponse() {
        return context -> {
            Livro origem = context.getSource();
            if (origem == null) {
                return null;
            }
            return new LivroResponse(
                    origem.getId(),
                    origem.getTitulo(),
                    origem.getAutor(),
                    origem.getIsbn(),
                    origem.getAnoPublicacao(),
                    origem.getGenero(),
                    origem.getDisponivel(),
                    origem.getDataInclusao(),
                    origem.getDataAtualizacao());
        };
    }

    private Converter<LivroRequest, Livro> livroRequestParaLivro() {
        return context -> {
            LivroRequest origem = context.getSource();
            if (origem == null) {
                return null;
            }
            return Livro.builder()
                    .titulo(origem.titulo())
                    .autor(origem.autor())
                    .isbn(origem.isbn())
                    .anoPublicacao(origem.anoPublicacao())
                    .genero(origem.genero())
                    .disponivel(origem.disponivel())
                    .build();
        };
    }
}
