package com.nimloth.library_books.repository;

import com.nimloth.library_books.model.GeneroPojo;
import com.nimloth.library_books.model.Livro;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.mongodb.repository.MongoRepository;

public interface LivroRepository extends MongoRepository<Livro, String> {

    boolean existsByIsbn(String isbn);

    boolean existsByIsbnAndIdNot(String isbn, String id);

    Page<Livro> findByGenero(GeneroPojo genero, Pageable pageable);
}
