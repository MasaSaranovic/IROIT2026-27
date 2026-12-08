package com.demo.bookstore_app.integration;

import com.demo.bookstore_app.models.Book;
import com.demo.bookstore_app.repositories.BookRepository;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
class BookControllerIntegrationTest {

    @Test
    void homeReportsApplicationStatus() throws Exception {
        mockMvc.perform(get("/"))
                .andExpect(status().isOk())
                .andExpect(content().string("Bookstore app is running"));
    }

    @Test
    void createsAndRetrievesBook() throws Exception {
        Book book = new Book("Dune", 120.0, "Frank Herbert", "Sci-fi", 1965);
        String body = mockMvc.perform(post("/book")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(book)))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.bookId").isNumber())
                .andReturn().getResponse().getContentAsString();
        Long id = objectMapper.readValue(body, Book.class).getBookId();

        mockMvc.perform(get("/book/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.bookName").value("Dune"));
    }

    @Test
    void reportsMissingBooks() throws Exception {
        mockMvc.perform(get("/book/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Cannot find book with this ID!"));
        mockMvc.perform(put("/book/999").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Cannot save this book!"));
        mockMvc.perform(delete("/book/-1"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Invalid ID!"));
    }

    @Test
    void reportsEmptyCatalog() throws Exception {
        mockMvc.perform(get("/book"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string("Cannot find any book!"));
        mockMvc.perform(get("/book/search"))
                .andExpect(status().isInternalServerError())
                .andExpect(content().string("Cannot find any book!"));
    }

    @ParameterizedTest
    @CsvSource({"title, dune", "author, herbert", "genre, SCI-FI"})
    void findsBooksBySearchFilter(String filter, String value) throws Exception {
        bookRepository.save(new Book("Dune", 120.0, "Frank Herbert", "Sci-fi", 1965));
        bookRepository.save(new Book("Emma", 95.0, "Jane Austen", "Novel", 1815));

        mockMvc.perform(get("/book/search").param(filter, value))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].bookName").value("Dune"));
    }

    @Test
    void listsBooksWithoutSearchFilters() throws Exception {
        bookRepository.save(new Book("Dune", 120.0, "Frank Herbert", "Sci-fi", 1965));

        mockMvc.perform(get("/book"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bookName").value("Dune"));
        mockMvc.perform(get("/book/search"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].bookName").value("Dune"));
    }

    @Test
    void filtersBooksByPriceAndRejectsReversedRange() throws Exception {
        bookRepository.save(new Book("Dune", 120.0, "Frank Herbert", "Sci-fi", 1965));
        bookRepository.save(new Book("Emma", 95.0, "Jane Austen", "Novel", 1815));

        mockMvc.perform(get("/book/price").param("minPrice", "100").param("maxPrice", "120"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].bookName").value("Dune"));
        mockMvc.perform(get("/book/price").param("minPrice", "120").param("maxPrice", "100"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void countsBooksByGenre() throws Exception {
        bookRepository.save(new Book("Dune", 120.0, "Frank Herbert", "Sci-fi", 1965));
        bookRepository.save(new Book("Dune Messiah", 110.0, "Frank Herbert", "Sci-fi", 1969));
        bookRepository.save(new Book("Emma", 95.0, "Jane Austen", "Novel", 1815));

        mockMvc.perform(get("/book/count-by-genre"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$['Sci-fi']").value(2))
                .andExpect(jsonPath("$.Novel").value(1));
    }

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private BookRepository bookRepository;

    @BeforeEach
    void cleanDatabase() {
        bookRepository.deleteAll();
    }

    @Test
    void testUpdateBook() throws Exception {
        Book existingBook = bookRepository.save(
                new Book("Existing Book", 200.00, "Existing Author", "Novel", 2003));
        Book updatedBook = new Book(
                "Updated Book", 130.00, "Updated Author", "Novel", 2003);

        MvcResult result = mockMvc.perform(put("/book/{bookId}", existingBook.getBookId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(updatedBook)))
                .andExpect(status().isOk())
                .andReturn();

        Book modifiedBook = objectMapper.readValue(
                result.getResponse().getContentAsString(), Book.class);

        assertEquals(existingBook.getBookId(), modifiedBook.getBookId());
        assertEquals(updatedBook.getBookName(), modifiedBook.getBookName());
        assertEquals(updatedBook.getAuthorName(), modifiedBook.getAuthorName());
    }

    @Test
    void testDeleteBook() throws Exception {
        Book existingBook = bookRepository.save(
                new Book("Existing Book", 230.00, "Existing Author", "Classic", 2023));

        mockMvc.perform(delete("/book/{bookId}", existingBook.getBookId()))
                .andExpect(status().isOk());

        assertFalse(bookRepository.existsById(existingBook.getBookId()));
    }
}
