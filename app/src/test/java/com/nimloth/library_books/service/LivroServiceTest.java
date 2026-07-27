package com.nimloth.library_books.service;

import com.nimloth.library_books.config.ModelMapperConfig;
import com.nimloth.library_books.dto.LivroRequest;
import com.nimloth.library_books.dto.LivroResponse;
import com.nimloth.library_books.dto.PaginaResponse;
import com.nimloth.library_books.exception.NegocioException;
import com.nimloth.library_books.model.GeneroPojo;
import com.nimloth.library_books.model.Livro;
import com.nimloth.library_books.repository.LivroRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class LivroServiceTest {

    @Mock
    private LivroRepository livroRepository;

    private LivroService livroService;

    @BeforeEach
    void setUp() {
        livroService = new LivroService(livroRepository, new ModelMapperConfig().modelMapper());
    }

    private LivroRequest requestValido() {
        return new LivroRequest("Duna", "Frank Herbert", "978-85-7657-853-3", 1965, GeneroPojo.FICCAO_CIENTIFICA, true);
    }

    private Livro livroSalvo() {
        return Livro.builder()
                .id("livro-1")
                .titulo("Duna")
                .autor("Frank Herbert")
                .isbn("978-85-7657-853-3")
                .anoPublicacao(1965)
                .genero(GeneroPojo.FICCAO_CIENTIFICA)
                .disponivel(true)
                .dataInclusao(LocalDateTime.now())
                .dataAtualizacao(LocalDateTime.now())
                .build();
    }

    @Nested
    @DisplayName("criar")
    class Criar {

        @Test
        @DisplayName("deve criar o livro quando o isbn ainda nao existe")
        void deveCriarLivro_quandoIsbnNaoExiste() {
            LivroRequest request = requestValido();
            when(livroRepository.existsByIsbn(request.isbn())).thenReturn(false);
            when(livroRepository.save(any(Livro.class))).thenReturn(livroSalvo());

            LivroResponse resposta = livroService.criar(request);

            assertThat(resposta.id()).isEqualTo("livro-1");
            assertThat(resposta.titulo()).isEqualTo("Duna");
            assertThat(resposta.disponivel()).isTrue();
            verify(livroRepository).save(any(Livro.class));
        }

        @Test
        @DisplayName("deve lancar NegocioException quando o isbn ja existe")
        void deveLancarExcecao_quandoIsbnJaExiste() {
            LivroRequest request = requestValido();
            when(livroRepository.existsByIsbn(request.isbn())).thenReturn(true);

            assertThatThrownBy(() -> livroService.criar(request))
                    .isInstanceOf(NegocioException.class)
                    .extracting("codigo")
                    .isEqualTo("ISBN_DUPLICADO");
            verify(livroRepository, never()).save(any());
        }

        @Test
        @DisplayName("deve usar disponivel=true por padrao quando nao informado")
        void deveUsarDisponivelPadrao_quandoNaoInformado() {
            LivroRequest request = new LivroRequest("1984", "George Orwell", "978-0-452-28423-4", 1949, GeneroPojo.FICCAO_CIENTIFICA, null);
            when(livroRepository.existsByIsbn(request.isbn())).thenReturn(false);
            when(livroRepository.save(any(Livro.class))).thenAnswer(invocation -> invocation.getArgument(0));

            LivroResponse resposta = livroService.criar(request);

            assertThat(resposta.disponivel()).isTrue();
        }
    }

    @Nested
    @DisplayName("buscarPorId")
    class BuscarPorId {

        @Test
        @DisplayName("deve retornar o livro quando o id existe")
        void deveRetornarLivro_quandoExiste() {
            when(livroRepository.findById("livro-1")).thenReturn(Optional.of(livroSalvo()));

            LivroResponse resposta = livroService.buscarPorId("livro-1");

            assertThat(resposta.id()).isEqualTo("livro-1");
        }

        @Test
        @DisplayName("deve lancar NegocioException 404 quando o id nao existe")
        void deveLancarExcecao_quandoNaoExiste() {
            when(livroRepository.findById("inexistente")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> livroService.buscarPorId("inexistente"))
                    .isInstanceOf(NegocioException.class)
                    .extracting("status")
                    .isEqualTo(HttpStatus.NOT_FOUND);
        }
    }

    @Nested
    @DisplayName("listar")
    class Listar {

        @Test
        @DisplayName("deve listar todos os livros paginados quando nenhum filtro e informado")
        void deveListarTodos_semFiltro() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Livro> pagina = new PageImpl<>(List.of(livroSalvo()), pageable, 1);
            when(livroRepository.findAll(pageable)).thenReturn(pagina);

            PaginaResponse<LivroResponse> resposta = livroService.listar(0, 10, null);

            assertThat(resposta.conteudo()).hasSize(1);
            assertThat(resposta.totalElementos()).isEqualTo(1);
            verify(livroRepository, never()).findByGenero(any(), any());
        }

        @Test
        @DisplayName("deve filtrar por genero quando informado")
        void deveFiltrarPorGenero_quandoInformado() {
            Pageable pageable = PageRequest.of(0, 10);
            Page<Livro> pagina = new PageImpl<>(List.of(livroSalvo()), pageable, 1);
            when(livroRepository.findByGenero(GeneroPojo.FICCAO_CIENTIFICA, pageable)).thenReturn(pagina);

            PaginaResponse<LivroResponse> resposta = livroService.listar(0, 10, GeneroPojo.FICCAO_CIENTIFICA);

            assertThat(resposta.conteudo()).hasSize(1);
            verify(livroRepository, never()).findAll(any(Pageable.class));
        }
    }

    @Nested
    @DisplayName("atualizar")
    class Atualizar {

        @Test
        @DisplayName("deve atualizar o livro quando ele existe e o isbn continua unico")
        void deveAtualizarLivro_quandoExiste() {
            Livro existente = livroSalvo();
            LivroRequest request = new LivroRequest("Duna - Edicao especial", "Frank Herbert", existente.getIsbn(), 1965, GeneroPojo.FICCAO_CIENTIFICA, false);
            when(livroRepository.findById("livro-1")).thenReturn(Optional.of(existente));
            when(livroRepository.existsByIsbnAndIdNot(request.isbn(), "livro-1")).thenReturn(false);
            when(livroRepository.save(any(Livro.class))).thenAnswer(invocation -> invocation.getArgument(0));

            LivroResponse resposta = livroService.atualizar("livro-1", request);

            assertThat(resposta.titulo()).isEqualTo("Duna - Edicao especial");
            assertThat(resposta.disponivel()).isFalse();
        }

        @Test
        @DisplayName("deve lancar NegocioException 404 quando o livro nao existe")
        void deveLancarExcecao_quandoNaoExiste() {
            when(livroRepository.findById("inexistente")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> livroService.atualizar("inexistente", requestValido()))
                    .isInstanceOf(NegocioException.class)
                    .extracting("codigo")
                    .isEqualTo("LIVRO_NAO_ENCONTRADO");
            verify(livroRepository, never()).save(any());
        }

        @Test
        @DisplayName("deve lancar NegocioException quando o isbn ja pertence a outro livro")
        void deveLancarExcecao_quandoIsbnPertenceAOutroLivro() {
            Livro existente = livroSalvo();
            LivroRequest request = requestValido();
            when(livroRepository.findById("livro-1")).thenReturn(Optional.of(existente));
            when(livroRepository.existsByIsbnAndIdNot(request.isbn(), "livro-1")).thenReturn(true);

            assertThatThrownBy(() -> livroService.atualizar("livro-1", request))
                    .isInstanceOf(NegocioException.class)
                    .extracting("codigo")
                    .isEqualTo("ISBN_DUPLICADO");
            verify(livroRepository, never()).save(any());
        }
    }

    @Nested
    @DisplayName("deletar")
    class Deletar {

        @Test
        @DisplayName("deve remover o livro quando ele existe")
        void deveRemoverLivro_quandoExiste() {
            when(livroRepository.findById("livro-1")).thenReturn(Optional.of(livroSalvo()));

            livroService.deletar("livro-1");

            verify(livroRepository, times(1)).deleteById("livro-1");
        }

        @Test
        @DisplayName("deve lancar NegocioException 404 quando o livro nao existe")
        void deveLancarExcecao_quandoNaoExiste() {
            when(livroRepository.findById("inexistente")).thenReturn(Optional.empty());

            assertThatThrownBy(() -> livroService.deletar("inexistente"))
                    .isInstanceOf(NegocioException.class);
            verify(livroRepository, never()).deleteById(anyString());
        }
    }
}
