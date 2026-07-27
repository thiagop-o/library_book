package com.nimloth.library_books.service;

import com.nimloth.library_books.dto.LivroRequest;
import com.nimloth.library_books.dto.LivroResponse;
import com.nimloth.library_books.dto.PaginaResponse;
import com.nimloth.library_books.exception.NegocioException;
import com.nimloth.library_books.model.GeneroPojo;
import com.nimloth.library_books.model.Livro;
import com.nimloth.library_books.repository.LivroRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.modelmapper.ModelMapper;
import org.springframework.cache.annotation.CacheEvict;
import org.springframework.cache.annotation.Cacheable;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;

@Slf4j
@Service
@RequiredArgsConstructor
public class LivroService {

    private static final String CACHE_NAME = "livro";

    private final LivroRepository livroRepository;
    private final ModelMapper modelMapper;

    public LivroResponse criar(LivroRequest request) {
        if (livroRepository.existsByIsbn(request.isbn())) {
            throw new NegocioException(
                    "ISBN_DUPLICADO",
                    "Já existe um livro cadastrado com o ISBN '%s'.".formatted(request.isbn()),
                    HttpStatus.CONFLICT);
        }

        Livro livro = modelMapper.map(request, Livro.class);
        livro.setDisponivel(request.disponivel() != null ? request.disponivel() : Boolean.TRUE);
        LocalDateTime agora = LocalDateTime.now();
        livro.setDataInclusao(agora);
        livro.setDataAtualizacao(agora);

        Livro salvo = livroRepository.save(livro);
        log.info("Livro criado com id {}", salvo.getId());
        return toResponse(salvo);
    }

    @Cacheable(cacheNames = CACHE_NAME, key = "#id")
    public LivroResponse buscarPorId(String id) {
        Livro livro = buscarOuFalhar(id);
        return toResponse(livro);
    }

    public PaginaResponse<LivroResponse> listar(int pagina, int tamanho, GeneroPojo genero) {
        Pageable pageable = PageRequest.of(pagina, tamanho);
        Page<Livro> resultado = genero != null
                ? livroRepository.findByGenero(genero, pageable)
                : livroRepository.findAll(pageable);
        return PaginaResponse.de(resultado.map(this::toResponse));
    }

    @CacheEvict(cacheNames = CACHE_NAME, key = "#id")
    public LivroResponse atualizar(String id, LivroRequest request) {
        Livro livro = buscarOuFalhar(id);

        if (livroRepository.existsByIsbnAndIdNot(request.isbn(), id)) {
            throw new NegocioException(
                    "ISBN_DUPLICADO",
                    "Já existe um livro cadastrado com o ISBN '%s'.".formatted(request.isbn()),
                    HttpStatus.CONFLICT);
        }

        livro.setTitulo(request.titulo());
        livro.setAutor(request.autor());
        livro.setIsbn(request.isbn());
        livro.setAnoPublicacao(request.anoPublicacao());
        livro.setGenero(request.genero());
        livro.setDisponivel(request.disponivel() != null ? request.disponivel() : livro.getDisponivel());
        livro.setDataAtualizacao(LocalDateTime.now());

        Livro atualizado = livroRepository.save(livro);
        log.info("Livro {} atualizado", id);
        return toResponse(atualizado);
    }

    @CacheEvict(cacheNames = CACHE_NAME, key = "#id")
    public void deletar(String id) {
        buscarOuFalhar(id);
        livroRepository.deleteById(id);
        log.info("Livro {} removido", id);
    }

    private Livro buscarOuFalhar(String id) {
        return livroRepository.findById(id)
                .orElseThrow(() -> new NegocioException(
                        "LIVRO_NAO_ENCONTRADO",
                        "Livro com id '%s' não encontrado.".formatted(id),
                        HttpStatus.NOT_FOUND));
    }

    private LivroResponse toResponse(Livro livro) {
        return modelMapper.map(livro, LivroResponse.class);
    }
}
