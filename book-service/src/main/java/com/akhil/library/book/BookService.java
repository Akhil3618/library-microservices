package com.akhil.library.book;

import com.akhil.library.book.error.BookNotFoundException;
import com.akhil.library.book.error.BusinessRuleException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional(readOnly = true)
public class BookService {

    private final BookRepository bookRepository;

    public BookService(BookRepository bookRepository) {
        this.bookRepository = bookRepository;
    }

    @Transactional
    public BookResponse create(BookRequest request) {
        if (bookRepository.existsByIsbn(request.isbn())) {
            throw new BusinessRuleException("A book with ISBN " + request.isbn() + " already exists");
        }
        Book book = new Book(request.isbn(), request.title(), request.author(), request.totalCopies());
        return BookResponse.from(bookRepository.save(book));
    }

    public List<BookResponse> findAll() {
        return bookRepository.findAll().stream().map(BookResponse::from).toList();
    }

    public BookResponse findById(Long id) {
        return BookResponse.from(findBook(id));
    }

    @Transactional
    public BookResponse checkout(Long id) {
        if (bookRepository.takeCopy(id) == 0) {
            Book book = findBook(id);
            throw new BusinessRuleException("No copies of '" + book.getTitle() + "' are available");
        }
        return BookResponse.from(findBook(id));
    }

    @Transactional
    public BookResponse returnCopy(Long id) {
        if (bookRepository.putBackCopy(id) == 0) {
            Book book = findBook(id);
            throw new BusinessRuleException("All copies of '" + book.getTitle() + "' are already in the library");
        }
        return BookResponse.from(findBook(id));
    }

    private Book findBook(Long id) {
        return bookRepository.findById(id).orElseThrow(() -> new BookNotFoundException(id));
    }
}
