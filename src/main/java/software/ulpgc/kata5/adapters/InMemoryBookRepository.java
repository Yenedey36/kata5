package software.ulpgc.kata5.adapters;

import software.ulpgc.kata5.domain.model.Book;
import software.ulpgc.kata5.ports.BookRepository;

import java.util.List;
import java.util.Optional;

public class InMemoryBookRepository implements BookRepository {
    private final List<Book> books = List.of(
            new Book(1, "Clean Architecture", "Robert C. Martin", 2017, true),
            new Book(2, "Designing Data-Intensive Applications", "Martin Kleppmann", 2017, true),
            new Book(3, "Refactoring", "Martin Fowler", 2018, false)
    );

    @Override
    public List<Book> findAll() {
        return books;
    }

    @Override
    public Optional<Book> findById(int id) {
        return books.stream()
                .filter(book -> book.id() == id)
                .findFirst();
    }
}
