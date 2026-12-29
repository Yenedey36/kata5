package software.ulpgc.kata5.domain;

import software.ulpgc.kata5.domain.model.Book;
import software.ulpgc.kata5.ports.BookRepository;

import java.util.List;
import java.util.NoSuchElementException;

public class BookService {
    private final BookRepository repository;

    public BookService(BookRepository repository) {
        this.repository = repository;
    }

    public List<Book> getAllBooks() {
        return repository.findAll();
    }

    public Book getBookById(int id) {
        if (id <= 0) {
            throw new IllegalArgumentException("Book id must be positive: " + id);
        }
        return repository.findById(id)
                .orElseThrow(() -> new NoSuchElementException("Book not found with id: " + id));
    }
}
