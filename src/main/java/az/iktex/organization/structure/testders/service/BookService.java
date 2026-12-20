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

import lombok.RequiredArgsConstructor;

import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional(readOnly = true)
public class BookService {

    private final BookRepository bookRepository;
    private final AuthorRepository authorRepository;
    private final AuthorBookRepository authorBookRepository;
    private final BookMapper bookMapper;

    // Yeni kitab yaradır.
    @Transactional
    public BookResponse createBook(BookRequest request) {

        if (bookRepository.existsByTitle(request.title())) {
            throw new AlreadyExistsException(ErrorCode.BOOK_ALREADY_EXISTS, request.title());
        }

        Book book = bookMapper.toEntity(request);

        Book savedBook = bookRepository.save(book);

        return bookMapper.toResponse(savedBook);
    }

    // ID üzrə kitabı müəllifləri ilə birlikdə tapır.
    public BookResponse getBookById(Long id) {

        Book book = bookRepository.findByIdWithAuthors(id)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.BOOK_NOT_FOUND, id));

        return bookMapper.toDetailResponse(book);
    }

    // Bütün kitabları qaytarır.
    public List<BookResponse> getAllBooks() {

        return bookMapper.toResponseList(bookRepository.findAll());
    }

    // Başlığında verilmiş sözü saxlayan kitabları tapır.
    public List<BookResponse> searchBooksByTitle(String title) {

        return bookMapper.toResponseList(
                bookRepository.findByTitleContainingIgnoreCase(title));
    }

    // Verilmiş qiymətdən ucuz kitabları qiymətə görə sıralayır.
    public List<BookResponse> getBooksCheaperThan(BigDecimal price) {

        return bookMapper.toResponseList(
                bookRepository.findByPriceLessThan(
                        price,
                        Sort.by(Sort.Direction.ASC, "price")
                ));
    }

    // Kitab məlumatlarını yeniləyir.
    @Transactional
    public BookResponse updateBook(Long id, BookRequest request) {

        Book book = bookRepository.findByIdWithAuthors(id)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.BOOK_NOT_FOUND, id));

        if (bookRepository.existsByTitle(request.title())
                && !book.getTitle().equals(request.title())) {
            throw new AlreadyExistsException(ErrorCode.BOOK_ALREADY_EXISTS, request.title());
        }

        bookMapper.updateEntity(request, book);

        return bookMapper.toDetailResponse(book);
    }

    // Müəllifi kitaba əlavə edir.
    @Transactional
    public BookResponse addAuthorToBook(Long bookId, Long authorId) {

        Book book = bookRepository.findByIdWithAuthors(bookId)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.BOOK_NOT_FOUND, bookId));

        Author author = authorRepository.findById(authorId)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.AUTHOR_NOT_FOUND, authorId));

        if (authorBookRepository.existsByAuthorIdAndBookId(authorId, bookId)) {
            throw new AlreadyExistsException(
                    ErrorCode.BOOK_AUTHOR_ALREADY_LINKED, authorId, bookId);
        }

        AuthorBook authorBook = new AuthorBook();
        authorBook.setAuthor(author);
        authorBook.setBook(book);

        book.getAuthorBooks().add(authorBook);
        author.getAuthorBooks().add(authorBook);

        authorBookRepository.save(authorBook);

        return bookMapper.toDetailResponse(book);
    }

    // Müəllifi kitabdan çıxarır.
    @Transactional
    public void removeAuthorFromBook(Long bookId, Long authorId) {

        AuthorBook authorBook = authorBookRepository
                .findByAuthorIdAndBookId(authorId, bookId)
                .orElseThrow(() ->
                        new NotFoundException(
                                ErrorCode.BOOK_AUTHOR_NOT_LINKED, authorId, bookId));

        Book book = authorBook.getBook();
        Author author = authorBook.getAuthor();

        book.getAuthorBooks().remove(authorBook);
        author.getAuthorBooks().remove(authorBook);

        authorBookRepository.delete(authorBook);
    }

    // Kitabı silir.
    @Transactional
    public void deleteBook(Long id) {

        Book book = bookRepository.findById(id)
                .orElseThrow(() ->
                        new NotFoundException(ErrorCode.BOOK_NOT_FOUND, id));

        bookRepository.delete(book);
    }
}