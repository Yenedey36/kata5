package software.ulpgc.kata5.ports;

import software.ulpgc.kata5.domain.model.Book;

import java.util.List;
import java.util.Optional;

public interface BookRepository {
    List<Book> findAll();
    Optional<Book> findById(int id);
}
