package az.iktex.organization.structure.testders.service;

import az.iktex.organization.structure.testders.dto.request.BookRequest;
import az.iktex.organization.structure.testders.dto.response.BookResponse;
import az.iktex.organization.structure.testders.entity.Author;
import az.iktex.organization.structure.testders.entity.AuthorBook;
import az.iktex.organization.structure.testders.entity.Book;
import az.iktex.organization.structure.testders.enums.ErrorCode;
import az.iktex.organization.structure.testders.exception.AlreadyExistsException;
import az.iktex.organization.structure.testders.exception.NotFoundException;
import az.iktex.organization.structure.testders.mapper.BookMapper;
import az.iktex.organization.structure.testders.repository.AuthorBookRepository;
import az.iktex.organization.structure.testders.repository.AuthorRepository;
import az.iktex.organization.structure.testders.repository.BookRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Sort;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class BookServiceTest {

    @Mock
    private BookRepository bookRepository;

    @Mock
    private AuthorRepository authorRepository;

    @Mock
    private AuthorBookRepository authorBookRepository;

    @Mock
    private BookMapper bookMapper;

    @InjectMocks
    private BookService bookService;

    private Book createBook(Long id, String title) {
        Book b = new Book();
        b.setId(id);
        b.setTitle(title);
        b.setAuthorBooks(new ArrayList<>());
        return b;
    }

    private Author createAuthor(Long id) {
        Author a = new Author();
        a.setId(id);
        a.setAuthorBooks(new ArrayList<>());
        return a;
    }

    // --- createBook ---

    @Test
    void createBook_alreadyExists_throws() {
        BookRequest req = mock(BookRequest.class);
        when(req.title()).thenReturn("Clean Code");
        when(bookRepository.existsByTitle("Clean Code")).thenReturn(true);

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> bookService.createBook(req));
        assertEquals(ErrorCode.BOOK_ALREADY_EXISTS, ex.getErrorCode());
        verify(bookRepository, never()).save(any());
    }

    @Test
    void createBook_success() {
        BookRequest req = mock(BookRequest.class);
        when(req.title()).thenReturn("Clean Code");
        Book entity = new Book();
        Book saved = new Book();
        BookResponse expected = mock(BookResponse.class);

        when(bookRepository.existsByTitle("Clean Code")).thenReturn(false);
        when(bookMapper.toEntity(req)).thenReturn(entity);
        when(bookRepository.save(entity)).thenReturn(saved);
        when(bookMapper.toResponse(saved)).thenReturn(expected);

        assertSame(expected, bookService.createBook(req));
    }

    // --- getBookById ---

    @Test
    void getBookById_notFound_throws() {
        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> bookService.getBookById(1L));
        assertEquals(ErrorCode.BOOK_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void getBookById_success() {
        Book book = createBook(1L, "Clean Code");
        BookResponse expected = mock(BookResponse.class);
        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.of(book));
        when(bookMapper.toDetailResponse(book)).thenReturn(expected);

        assertSame(expected, bookService.getBookById(1L));
    }

    // --- getAllBooks / searchBooksByTitle / getBooksCheaperThan ---

    @Test
    void getAllBooks_returnsMappedList() {
        List<Book> list = List.of(createBook(1L, "A"));
        List<BookResponse> expected = List.of(mock(BookResponse.class));
        when(bookRepository.findAll()).thenReturn(list);
        when(bookMapper.toResponseList(list)).thenReturn(expected);

        assertSame(expected, bookService.getAllBooks());
    }

    @Test
    void searchBooksByTitle_returnsMappedList() {
        List<Book> list = List.of(createBook(1L, "Java"));
        List<BookResponse> expected = List.of(mock(BookResponse.class));
        when(bookRepository.findByTitleContainingIgnoreCase("java")).thenReturn(list);
        when(bookMapper.toResponseList(list)).thenReturn(expected);

        assertSame(expected, bookService.searchBooksByTitle("java"));
    }

    @Test
    void getBooksCheaperThan_returnsSortedMappedList() {
        List<Book> list = List.of(createBook(1L, "Cheap"));
        List<BookResponse> expected = List.of(mock(BookResponse.class));
        when(bookRepository.findByPriceLessThan(
                eq(new BigDecimal("50")),
                eq(Sort.by(Sort.Direction.ASC, "price"))))
                .thenReturn(list);
        when(bookMapper.toResponseList(list)).thenReturn(expected);

        assertSame(expected, bookService.getBooksCheaperThan(new BigDecimal("50")));
    }

    // --- updateBook ---

    @Test
    void updateBook_notFound_throws() {
        BookRequest req = mock(BookRequest.class);
        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> bookService.updateBook(1L, req));
        assertEquals(ErrorCode.BOOK_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void updateBook_titleExistsDifferent_throws() {
        Book existing = createBook(1L, "Old Title");
        BookRequest req = mock(BookRequest.class);
        when(req.title()).thenReturn("Taken Title");
        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.of(existing));
        when(bookRepository.existsByTitle("Taken Title")).thenReturn(true);

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> bookService.updateBook(1L, req));
        assertEquals(ErrorCode.BOOK_ALREADY_EXISTS, ex.getErrorCode());
        verify(bookMapper, never()).updateEntity(any(), any());
    }

    @Test
    void updateBook_sameTitle_success() {
        Book existing = createBook(1L, "Same Title");
        BookRequest req = mock(BookRequest.class);
        when(req.title()).thenReturn("Same Title");
        BookResponse expected = mock(BookResponse.class);

        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.of(existing));
        when(bookRepository.existsByTitle("Same Title")).thenReturn(true);
        when(bookMapper.toDetailResponse(existing)).thenReturn(expected);

        assertSame(expected, bookService.updateBook(1L, req));
        verify(bookMapper).updateEntity(req, existing);
    }

    @Test
    void updateBook_newUniqueTitle_success() {
        Book existing = createBook(1L, "Old Title");
        BookRequest req = mock(BookRequest.class);
        when(req.title()).thenReturn("New Title");
        BookResponse expected = mock(BookResponse.class);

        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.of(existing));
        when(bookRepository.existsByTitle("New Title")).thenReturn(false);
        when(bookMapper.toDetailResponse(existing)).thenReturn(expected);

        assertSame(expected, bookService.updateBook(1L, req));
        verify(bookMapper).updateEntity(req, existing);
    }

    // --- addAuthorToBook ---

    @Test
    void addAuthorToBook_bookNotFound_throws() {
        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> bookService.addAuthorToBook(1L, 2L));
        assertEquals(ErrorCode.BOOK_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void addAuthorToBook_authorNotFound_throws() {
        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.of(createBook(1L, "B")));
        when(authorRepository.findById(2L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> bookService.addAuthorToBook(1L, 2L));
        assertEquals(ErrorCode.AUTHOR_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void addAuthorToBook_alreadyLinked_throws() {
        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.of(createBook(1L, "B")));
        when(authorRepository.findById(2L)).thenReturn(Optional.of(createAuthor(2L)));
        when(authorBookRepository.existsByAuthorIdAndBookId(2L, 1L)).thenReturn(true);

        AlreadyExistsException ex = assertThrows(AlreadyExistsException.class,
                () -> bookService.addAuthorToBook(1L, 2L));
        assertEquals(ErrorCode.BOOK_AUTHOR_ALREADY_LINKED, ex.getErrorCode());
        verify(authorBookRepository, never()).save(any());
    }

    @Test
    void addAuthorToBook_success() {
        Book book = createBook(1L, "B");
        Author author = createAuthor(2L);
        BookResponse expected = mock(BookResponse.class);

        when(bookRepository.findByIdWithAuthors(1L)).thenReturn(Optional.of(book));
        when(authorRepository.findById(2L)).thenReturn(Optional.of(author));
        when(authorBookRepository.existsByAuthorIdAndBookId(2L, 1L)).thenReturn(false);
        when(bookMapper.toDetailResponse(book)).thenReturn(expected);

        assertSame(expected, bookService.addAuthorToBook(1L, 2L));
        assertEquals(1, book.getAuthorBooks().size());
        assertEquals(1, author.getAuthorBooks().size());
        verify(authorBookRepository).save(any(AuthorBook.class));
    }

    // --- removeAuthorFromBook ---

    @Test
    void removeAuthorFromBook_notLinked_throws() {
        when(authorBookRepository.findByAuthorIdAndBookId(2L, 1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> bookService.removeAuthorFromBook(1L, 2L));
        assertEquals(ErrorCode.BOOK_AUTHOR_NOT_LINKED, ex.getErrorCode());
    }

    @Test
    void removeAuthorFromBook_success() {
        Book book = createBook(1L, "B");
        Author author = createAuthor(2L);
        AuthorBook ab = new AuthorBook();
        ab.setBook(book);
        ab.setAuthor(author);
        book.getAuthorBooks().add(ab);
        author.getAuthorBooks().add(ab);

        when(authorBookRepository.findByAuthorIdAndBookId(2L, 1L)).thenReturn(Optional.of(ab));

        bookService.removeAuthorFromBook(1L, 2L);

        assertTrue(book.getAuthorBooks().isEmpty());
        assertTrue(author.getAuthorBooks().isEmpty());
        verify(authorBookRepository).delete(ab);
    }

    // --- deleteBook ---

    @Test
    void deleteBook_notFound_throws() {
        when(bookRepository.findById(1L)).thenReturn(Optional.empty());

        NotFoundException ex = assertThrows(NotFoundException.class,
                () -> bookService.deleteBook(1L));
        assertEquals(ErrorCode.BOOK_NOT_FOUND, ex.getErrorCode());
    }

    @Test
    void deleteBook_success() {
        Book book = createBook(1L, "B");
        when(bookRepository.findById(1L)).thenReturn(Optional.of(book));

        bookService.deleteBook(1L);

        verify(bookRepository).delete(book);
    }
}