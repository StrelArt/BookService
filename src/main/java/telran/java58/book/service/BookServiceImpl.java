package telran.java58.book.service;

import jakarta.annotation.PostConstruct;
import lombok.RequiredArgsConstructor;
import org.modelmapper.ModelMapper;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import telran.java58.book.dao.AuthorRepository;
import telran.java58.book.dao.BookRepository;
import telran.java58.book.dao.PublisherRepository;
import telran.java58.book.dto.AuthorDto;
import telran.java58.book.dto.BookDto;
import telran.java58.book.dto.exceptions.EntityExistsException;
import telran.java58.book.dto.exceptions.NotFoundException;
import telran.java58.book.model.Author;
import telran.java58.book.model.Book;
import telran.java58.book.model.Publisher;

import java.util.Set;
import java.util.stream.Collectors;

@Service
@RequiredArgsConstructor
public class BookServiceImpl implements BookService {
    private final BookRepository bookRepository;
    private final AuthorRepository authorRepository;
    private final PublisherRepository publisherRepository;
    private final ModelMapper modelMapper;

    @PostConstruct
    public void init(){
        modelMapper.typeMap(Book.class, BookDto.class).addMappings(mapper -> mapper.map(src -> src.getPublisher().getPublisherName(), BookDto::setPublisher));
    }


    @Override
    @Transactional
    public void addBook(BookDto bookDto) {
        if(bookRepository.existsById(bookDto.getIsbn())){
            throw new EntityExistsException();
        }
        // Publisher
        Publisher publisher = publisherRepository.findById(bookDto.getPublisher())
                .orElseGet(() -> publisherRepository.save(new Publisher(bookDto.getPublisher())));
        // Authors
        Set<Author> authors = bookDto.getAuthors().stream()
                .map(a -> authorRepository.findById(a.getAuthorName())
                        .orElseGet(() -> authorRepository.save(new Author(a.getAuthorName(), a.getBirthDate()))))
                .collect(Collectors.toSet());
        Book book = new Book(bookDto.getIsbn(), bookDto.getTitle(), authors, publisher);
        bookRepository.save(book);
    }

    @Override
    @Transactional
    public BookDto deleteBook(String isbn) {
        Book book = bookRepository.findById(isbn).orElseThrow(NotFoundException::new);
        BookDto bookDto = modelMapper.map(book, BookDto.class);
        bookRepository.delete(book);

        for(Author author: book.getAuthors()){
            boolean isAuthorUsed = bookRepository.existsByAuthorsContaining(author);
            if(!isAuthorUsed){
                authorRepository.delete(author);
            }
        }

        Publisher publisher = book.getPublisher();
        boolean isPublisherUsed = bookRepository.existsByPublisher(publisher);
        if(!isPublisherUsed){
            publisherRepository.delete(publisher);
        }
        return bookDto;
    }

    @Override
    @Transactional
    public BookDto updateBookTitle(String isbn, String title) {
        Book book = bookRepository.findById(isbn).orElseThrow(NotFoundException::new);
        book.setTitle(title);
        return modelMapper.map(book, BookDto.class);
    }

    @Override
    public BookDto getBook(String isbn) {
        Book book = bookRepository.findById(isbn).orElseThrow(NotFoundException::new);
        return modelMapper.map(book, BookDto.class);
    }

    @Override
    @Transactional(readOnly = true)
    public Iterable<BookDto> findBooksByAuthor(String authorName) {
        return bookRepository.findByAuthorsAuthorNameContainingIgnoreCase(authorName)
                .map(b -> modelMapper.map(b, BookDto.class))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Iterable<BookDto> findBooksByPublisher(String publisherName) {
        return bookRepository.findByPublisherPublisherNameContainingIgnoreCase(publisherName)
                .map(b -> modelMapper.map(b, BookDto.class))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Iterable<AuthorDto> findBookAuthors(String isbn) {
        Book book = bookRepository.findById(isbn).orElseThrow(NotFoundException::new);
        return book.getAuthors().stream()
                .map(a -> modelMapper.map(a, AuthorDto.class))
                .toList();
    }

    @Override
    @Transactional(readOnly = true)
    public Iterable<String> findPublishersByAuthor(String authorName) {
        return bookRepository.findByAuthorsAuthorNameContainingIgnoreCase(authorName)
                .map(b -> b.getPublisher().getPublisherName())
                .distinct()
                .toList();
    }

    @Override
    @Transactional
    public AuthorDto removeAuthor(String authorName) {
        Author author = authorRepository.findById(authorName).orElseThrow(NotFoundException::new);

        bookRepository.findByAuthorsAuthorNameContainingIgnoreCase(authorName)
                .forEach(b -> {
                    b.getAuthors().remove(author);
                    if(b.getAuthors().isEmpty()){
                        bookRepository.delete(b);
                    } else {
                    bookRepository.save(b);}
                });

        authorRepository.delete(author);
        return modelMapper.map(author, AuthorDto.class);
    }
}
