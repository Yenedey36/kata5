package software.ulpgc.kata5.adapters;

import software.ulpgc.kata5.domain.model.Book;

public record BookV1Dto(int id, String title, String author) {
    public static BookV1Dto from(Book book) {
        return new BookV1Dto(book.id(), book.title(), book.author());
    }
}
