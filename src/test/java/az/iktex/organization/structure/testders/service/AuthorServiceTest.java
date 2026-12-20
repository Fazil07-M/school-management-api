package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.dto.request.AuthorRequest;
import az.iktex.organization.structure.testders.dto.response.AuthorResponse;
import az.iktex.organization.structure.testders.dto.response.BookResponse;
import az.iktex.organization.structure.testders.entity.Author;
import az.iktex.organization.structure.testders.entity.AuthorBook;
import az.iktex.organization.structure.testders.entity.Book;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.AuthorMapper;
import az.iktex.organization.structure.testders.mapper.BookMapper;
import az.iktex.organization.structure.testders.repository.AuthorRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AuthorServiceTest {

    @Mock
    private AuthorRepository authorRepository;

    @Mock
    private AuthorMapper authorMapper;

    @Mock
    private BookMapper bookMapper;

    @InjectMocks
    private AuthorService authorService;

    // --- createAuthor ---

    @Test
    void createAuthor_success() {
        AuthorRequest req = mock(AuthorRequest.class);
        Author entity = new Author();
        Author saved = new Author();
        AuthorResponse expected = mock(AuthorResponse.class);

        when(authorMapper.toEntity(req)).thenReturn(entity);
        when(authorRepository.save(entity)).thenReturn(saved);
        when(authorMapper.toResponse(saved)).thenReturn(expected);

        assertSame(expected, authorService.createAuthor(req));
        verify(authorRepository).save(entity);
    }

    // --- getAuthorById ---

    @Test
    void getAuthorById_success() {
        Author author = new Author();
        AuthorResponse expected = mock(AuthorResponse.class);

        when(authorRepository.findById(1L)).thenReturn(Optional.of(author));
        when(authorMapper.toResponse(author)).thenReturn(expected);

        assertSame(expected, authorService.getAuthorById(1L));
    }

    @Test
    void getAuthorById_notFound_throws() {
        when(authorRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> authorService.getAuthorById(1L));
        assertEquals(ErrorCode.AUTHOR_NOT_FOUND, ex.getErrorCode());
    }

    // --- getAllAuthors / getAuthorsByCountry / getAuthorsWithoutBooks ---

    @Test
    void getAllAuthors_returnsMappedList() {
        List<Author> list = List.of(new Author());
        List<AuthorResponse> expected = List.of(mock(AuthorResponse.class));

        when(authorRepository.findAll()).thenReturn(list);
        when(authorMapper.toResponseList(list)).thenReturn(expected);

        assertSame(expected, authorService.getAllAuthors());
    }

    @Test
    void getAuthorsByCountry_returnsMappedList() {
        List<Author> list = List.of(new Author());
        List<AuthorResponse> expected = List.of(mock(AuthorResponse.class));

        when(authorRepository.findByCountry("Azerbaijan")).thenReturn(list);
        when(authorMapper.toResponseList(list)).thenReturn(expected);

        assertSame(expected, authorService.getAuthorsByCountry("Azerbaijan"));
    }

    @Test
    void getAuthorsWithoutBooks_returnsMappedList() {
        List<Author> list = List.of(new Author());
        List<AuthorResponse> expected = List.of(mock(AuthorResponse.class));

        when(authorRepository.findByAuthorBooksIsEmpty()).thenReturn(list);
        when(authorMapper.toResponseList(list)).thenReturn(expected);

        assertSame(expected, authorService.getAuthorsWithoutBooks());
    }

    // --- getBooksByAuthor ---

    @Test
    void getBooksByAuthor_notFound_throws() {
        when(authorRepository.findByIdWithBooks(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> authorService.getBooksByAuthor(1L));
        assertEquals(ErrorCode.AUTHOR_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void getBooksByAuthor_success() {
        Book book = new Book();
        AuthorBook authorBook = new AuthorBook();
        authorBook.setBook(book);

        Author author = new Author();
        author.setAuthorBooks(List.of(authorBook));

        BookResponse expectedBook = mock(BookResponse.class);

        when(authorRepository.findByIdWithBooks(1L)).thenReturn(Optional.of(author));
        when(bookMapper.toResponse(book)).thenReturn(expectedBook);

        List<BookResponse> result = authorService.getBooksByAuthor(1L);

        assertEquals(1, result.size());
        assertSame(expectedBook, result.get(0));
    }

    // --- updateAuthor ---

    @Test
    void updateAuthor_notFound_throws() {
        AuthorRequest req = mock(AuthorRequest.class);
        when(authorRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> authorService.updateAuthor(1L, req));
        assertEquals(ErrorCode.AUTHOR_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void updateAuthor_success() {
        AuthorRequest req = mock(AuthorRequest.class);
        Author author = new Author();
        AuthorResponse expected = mock(AuthorResponse.class);

        when(authorRepository.findById(1L)).thenReturn(Optional.of(author));
        when(authorMapper.toResponse(author)).thenReturn(expected);

        assertSame(expected, authorService.updateAuthor(1L, req));
        verify(authorMapper).updateEntity(req, author);
    }

    // --- deleteAuthor ---

    @Test
    void deleteAuthor_notFound_throws() {
        when(authorRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> authorService.deleteAuthor(1L));
        assertEquals(ErrorCode.AUTHOR_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void deleteAuthor_success() {
        Author author = new Author();
        when(authorRepository.findById(1L)).thenReturn(Optional.of(author));

        authorService.deleteAuthor(1L);

        verify(authorRepository).delete(author);
    }
}