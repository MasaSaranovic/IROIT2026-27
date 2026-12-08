package com.demo.bookstore_app.controllers;

import com.demo.bookstore_app.models.Book;
import com.demo.bookstore_app.services.BookService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@ExtendWith(MockitoExtension.class)
class BookControllerTest {
    @Mock
    private BookService bookService;

    @InjectMocks
    private BookController bookController;

    @Test
    void returnsServiceErrorWhenBookCannotBeCreated() throws Exception {
        when(bookService.saveBook(any(Book.class))).thenThrow(new Exception("Cannot save this book!"));

        MockMvcBuilders.standaloneSetup(bookController).build()
                .perform(post("/book").contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Cannot save this book!"));
    }
}
