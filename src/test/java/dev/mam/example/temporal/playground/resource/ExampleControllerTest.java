package dev.mam.example.temporal.playground.resource;

import static org.hamcrest.CoreMatchers.notNullValue;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.web.servlet.MockMvc;

import dev.mam.example.temporal.playground.config.WebSecurityConfig;

@WebMvcTest(ExampleController.class)
@Import(WebSecurityConfig.class)
class ExampleControllerTest {

    @Autowired
    private MockMvc mvc;

    @Test
    void testIndexGet() throws Exception {
        mvc.perform(get("/"))
                .andExpectAll(
                        status().isOk(),
                        content().string(notNullValue())
                );
    }
}
