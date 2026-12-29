package software.ulpgc.kata5.adapters;

import software.ulpgc.kata5.domain.model.Book;

public record BookV2Dto(int id, String title, String author, int year, boolean available) {
    public static BookV2Dto from(Book book) {
        return new BookV2Dto(book.id(), book.title(), book.author(), book.year(), book.available());
    }
}
