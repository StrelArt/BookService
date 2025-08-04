package telran.java58.book.dao;

import org.springframework.data.jpa.repository.JpaRepository;
import telran.java58.book.model.Author;
import telran.java58.book.model.Book;
import telran.java58.book.model.Publisher;

import java.util.stream.Stream;

public interface BookRepository extends JpaRepository<Book, String> {
//    boolean existsByAuthorsContaining(Author author);
//
//    boolean existsByPublisher(Publisher publisher);

    Stream<Book> findByAuthorsAuthorNameIgnoreCase(String authorName);

    Stream<Book> findByPublisherPublisherNameIgnoreCase(String publisherName);

    void deleteByAuthorsAuthorNameIgnoreCase(String authorName);
}
